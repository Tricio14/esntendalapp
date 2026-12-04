package com.smartclothesline.esntendalapp.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.smartclothesline.esntendalapp.bluetooth.WifiProvisioning.DeviceStatus
import com.smartclothesline.esntendalapp.utils.AppLog
import java.util.UUID

/**
 * BLE link to the ESP32 clothesline used during onboarding.
 *
 * Guarantees towards the UI:
 * - every callback is delivered on the main thread (GATT callbacks arrive on a binder thread);
 * - `sendWifiCredentials` only reports success once the device confirms `WIFI_OK`
 *   (or, for firmware that never sends a status, once the write is acknowledged and the
 *   status timeout has passed), and reports `WIFI_FAIL` as an error;
 * - credentials are validated before anything is sent and are never logged.
 *
 * Security note: the current firmware protocol is not encrypted. See
 * docs/security/BLE_WIFI_PROVISIONING.md for the planned Security 2 provisioning.
 */
@SuppressLint("MissingPermission") // permissions are requested by PairDeviceScreen before use
class Esp32BleManager(context: Context) {

    private val appContext = context.applicationContext
    private val bluetoothAdapter: BluetoothAdapter? =
        (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    private val scanner get() = bluetoothAdapter?.bluetoothLeScanner
    private val main = Handler(Looper.getMainLooper())

    private var bluetoothGatt: BluetoothGatt? = null
    private var provisioningCharacteristic: BluetoothGattCharacteristic? = null
    @Volatile private var notificationsEnabled = false

    private var isScanning = false
    private var currentScanCallback: ScanCallback? = null
    private val scanTimeout = Runnable {
        if (isScanning) {
            stopScanning()
            pendingScanFailed?.invoke()
            pendingScanFailed = null
        }
    }
    private var pendingScanFailed: (() -> Unit)? = null

    // Connection callbacks (one-shot)
    private var onConnectedCallback: (() -> Unit)? = null
    private var onConnectFailCallback: (() -> Unit)? = null

    // Provisioning callbacks (one-shot)
    private var wifiSuccessCallback: (() -> Unit)? = null
    private var wifiFailCallback: ((String) -> Unit)? = null
    private val statusTimeout = Runnable {
        // Notifications are enabled but the firmware never answered: keep the previous
        // behaviour (proceed) instead of blocking onboarding; the backend pairing still validates.
        AppLog.d(TAG, "No Wi-Fi status from device within timeout; proceeding")
        completeProvisioning(success = true)
    }

    // ---------------------------------------------------------------- scanning

    fun scanForDevice(onDeviceFound: (BluetoothDevice) -> Unit, onScanFailed: () -> Unit) {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled || scanner == null) {
            onScanFailed()
            return
        }
        stopScanning()

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                if (WifiProvisioning.isCandidateDeviceName(result.device.name)) {
                    main.post {
                        if (!isScanning) return@post
                        stopScanning()
                        pendingScanFailed = null
                        onDeviceFound(result.device)
                    }
                }
            }

            override fun onScanFailed(errorCode: Int) {
                AppLog.e(TAG, "BLE scan failed: $errorCode")
                main.post {
                    stopScanning()
                    pendingScanFailed?.invoke()
                    pendingScanFailed = null
                }
            }
        }

        currentScanCallback = callback
        pendingScanFailed = onScanFailed
        isScanning = true
        scanner?.startScan(callback)
        AppLog.d(TAG, "Scanning for clotheslines (max ${SCAN_TIMEOUT_MS / 1000}s)")
        main.postDelayed(scanTimeout, SCAN_TIMEOUT_MS)
    }

    fun stopScanning() {
        main.removeCallbacks(scanTimeout)
        currentScanCallback?.let { cb ->
            try { scanner?.stopScan(cb) } catch (e: IllegalStateException) { /* adapter turned off */ }
        }
        currentScanCallback = null
        isScanning = false
    }

    // -------------------------------------------------------------- connection

    fun connectToDevice(device: BluetoothDevice, onConnected: () -> Unit, onFail: () -> Unit) {
        closeGatt()
        onConnectedCallback = onConnected
        onConnectFailCallback = onFail
        bluetoothGatt = device.connectGatt(appContext, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    private val gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED) {
                AppLog.d(TAG, "Connected; negotiating MTU")
                if (!gatt.requestMtu(WifiProvisioning.PREFERRED_MTU)) gatt.discoverServices()
            } else {
                AppLog.e(TAG, "Disconnected (status=$status, state=$newState)")
                main.post { handleDisconnect() }
            }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            AppLog.d(TAG, "MTU=$mtu (status=$status)")
            gatt.discoverServices()
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            val characteristic = gatt.getService(SERVICE_UUID)?.getCharacteristic(CHAR_UUID)
            if (status != BluetoothGatt.GATT_SUCCESS || characteristic == null) {
                AppLog.e(TAG, "Provisioning service not found (status=$status)")
                main.post { failConnection() }
                return
            }
            provisioningCharacteristic = characteristic
            gatt.setCharacteristicNotification(characteristic, true)

            // Notifications only reach us if the device's CCCD is written; without a CCCD
            // (legacy firmware) we continue without status notifications.
            val cccd = characteristic.getDescriptor(CCCD_UUID)
            if (cccd == null || !writeDescriptor(gatt, cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)) {
                notificationsEnabled = false
                main.post { completeConnection() }
            }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (descriptor.uuid == CCCD_UUID) {
                notificationsEnabled = status == BluetoothGatt.GATT_SUCCESS
                AppLog.d(TAG, "Status notifications enabled=$notificationsEnabled")
                main.post { completeConnection() }
            }
        }

        override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            if (characteristic.uuid != CHAR_UUID) return
            main.post {
                if (wifiSuccessCallback == null) return@post
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    completeProvisioning(success = false, error = "O estendal não aceitou os dados (erro $status).")
                } else if (!notificationsEnabled) {
                    // Legacy firmware without status notifications: the acknowledged write is all we get.
                    AppLog.d(TAG, "Credentials delivered; device does not report Wi-Fi status")
                    completeProvisioning(success = true)
                } else {
                    AppLog.d(TAG, "Credentials delivered; waiting for device status")
                    main.removeCallbacks(statusTimeout)
                    main.postDelayed(statusTimeout, WifiProvisioning.STATUS_TIMEOUT_MS)
                }
            }
        }

        // Android 13+ (API 33)
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            onStatus(characteristic.uuid, value)
        }

        // Android 12 and lower
        @Deprecated("Deprecated in Java")
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            onStatus(characteristic.uuid, characteristic.value)
        }
    }

    private fun onStatus(uuid: UUID, value: ByteArray?) {
        if (uuid != CHAR_UUID) return
        val status = WifiProvisioning.parseStatus(value)
        AppLog.d(TAG, "Device status: $status")
        main.post {
            when (status) {
                DeviceStatus.WIFI_OK -> completeProvisioning(success = true)
                DeviceStatus.WIFI_FAIL ->
                    completeProvisioning(success = false, error = "Password incorreta ou rede inexistente.")
                DeviceStatus.UNKNOWN -> Unit
            }
        }
    }

    private fun completeConnection() {
        val cb = onConnectedCallback
        onConnectedCallback = null
        onConnectFailCallback = null
        cb?.invoke()
    }

    private fun failConnection() {
        val cb = onConnectFailCallback
        onConnectedCallback = null
        onConnectFailCallback = null
        closeGatt()
        cb?.invoke()
    }

    private fun handleDisconnect() {
        if (onConnectFailCallback != null) {
            failConnection()
        } else {
            completeProvisioning(success = false, error = "Ligação Bluetooth perdida.")
            closeGatt()
        }
    }

    // ------------------------------------------------------------ provisioning

    fun sendWifiCredentials(ssid: String, pass: String, onSuccess: () -> Unit, onFail: (String) -> Unit) {
        WifiProvisioning.validate(ssid, pass)?.let { onFail(it); return }

        val gatt = bluetoothGatt
        val characteristic = provisioningCharacteristic
        if (gatt == null || characteristic == null) {
            onFail("Característica de Bluetooth não encontrada no estendal.")
            return
        }

        wifiSuccessCallback = onSuccess
        wifiFailCallback = onFail

        val payload = WifiProvisioning.encode(ssid, pass)
        if (!writeCharacteristic(gatt, characteristic, payload)) {
            completeProvisioning(success = false, error = "Erro ao comunicar com o hardware.")
        }
    }

    private fun completeProvisioning(success: Boolean, error: String = "") {
        main.removeCallbacks(statusTimeout)
        val ok = wifiSuccessCallback
        val fail = wifiFailCallback
        wifiSuccessCallback = null
        wifiFailCallback = null
        if (success) ok?.invoke() else fail?.invoke(error)
    }

    // -------------------------------------------------------- version-safe I/O

    private fun writeCharacteristic(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(characteristic, value, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) ==
                BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            run {
                characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                characteristic.value = value
                gatt.writeCharacteristic(characteristic)
            }
        }

    private fun writeDescriptor(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, value: ByteArray): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, value) == BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            run {
                descriptor.value = value
                gatt.writeDescriptor(descriptor)
            }
        }

    // ------------------------------------------------------------------ teardown

    fun disconnect() {
        main.removeCallbacks(statusTimeout)
        onConnectedCallback = null
        onConnectFailCallback = null
        wifiSuccessCallback = null
        wifiFailCallback = null
        closeGatt()
    }

    private fun closeGatt() {
        bluetoothGatt?.let {
            it.disconnect()
            it.close()
        }
        bluetoothGatt = null
        provisioningCharacteristic = null
        notificationsEnabled = false
    }

    private companion object {
        const val TAG = "BLE"
        const val SCAN_TIMEOUT_MS = 20_000L
        val SERVICE_UUID: UUID = UUID.fromString("4fafc201-1fb5-459e-8fcc-c5c9c331914b")
        val CHAR_UUID: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26a8")
        /** Client Characteristic Configuration Descriptor (Bluetooth SIG standard). */
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
