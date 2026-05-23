package com.smartclothesline.esntendalapp.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.UUID

@SuppressLint("MissingPermission") // As permissões vão ser pedidas na interface!
class Esp32BleManager(private val context: Context) {

    private val bluetoothManager: BluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private val scanner = bluetoothAdapter?.bluetoothLeScanner
    private var bluetoothGatt: BluetoothGatt? = null

    // =======================================================
    // ⚠️ ATENÇÃO COLEGA DO ESP32! ⚠️
    // Ele vai precisar destes UUIDs no código do Arduino dele!
    // =======================================================
    private val SERVICE_UUID = UUID.fromString("4fafc201-1fb5-459e-8fcc-c5c9c331914b")
    private val CHAR_UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26a8")

    private var isScanning = false
    private val handler = Handler(Looper.getMainLooper())

    // Procura o Estendal durante 5 segundos
    fun scanForDevice(onDeviceFound: (BluetoothDevice) -> Unit, onScanFailed: () -> Unit) {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            onScanFailed()
            return
        }

        val scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device
                val deviceName = device.name ?: ""

                // Procura dispositivos que tenham "Estendal" ou "ESP32" no nome
                if (deviceName.contains("Estendal", ignoreCase = true) || deviceName.contains("ESP32", ignoreCase = true)) {
                    stopScan(this)
                    onDeviceFound(device)
                }
            }
        }

        isScanning = true
        scanner?.startScan(scanCallback)
        Log.d("BLE", "A procurar estendais...")

        // Para de procurar ao fim de 5 segundos se não encontrar nada
        handler.postDelayed({
            if (isScanning) {
                stopScan(scanCallback)
                onScanFailed()
            }
        }, 5000)
    }

    private fun stopScan(callback: ScanCallback) {
        isScanning = false
        scanner?.stopScan(callback)
    }

    // Liga-se ao dispositivo encontrado
    fun connectToDevice(device: BluetoothDevice, onConnected: () -> Unit, onFail: () -> Unit) {
        bluetoothGatt = device.connectGatt(context, false, object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    Log.d("BLE", "Ligado ao ESP32! A procurar serviços...")
                    gatt.discoverServices() // Procura os "canais" de comunicação
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    Log.e("BLE", "Desligado do ESP32.")
                    onFail()
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    // Encontrou os canais certos! Estamos prontos para enviar dados.
                    Handler(Looper.getMainLooper()).post { onConnected() }
                } else {
                    onFail()
                }
            }
        })
    }

    // Envia o Wi-Fi e a Password para o Estendal
    fun sendWifiCredentials(ssid: String, pass: String, onSuccess: () -> Unit, onFail: () -> Unit) {
        val gatt = bluetoothGatt ?: return onFail()
        val service = gatt.getService(SERVICE_UUID) ?: return onFail()
        val characteristic = service.getCharacteristic(CHAR_UUID) ?: return onFail()

        // Formata os dados separados por dois pontos (ex: "MEO-123:minhapassword")
        val message = "$ssid:$pass"
        characteristic.value = message.toByteArray(Charsets.UTF_8)

        // Envia para o ESP32!
        val success = gatt.writeCharacteristic(characteristic)
        if (success) {
            Handler(Looper.getMainLooper()).post { onSuccess() }
        } else {
            Handler(Looper.getMainLooper()).post { onFail() }
        }
    }

    fun disconnect() {
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
    }
}