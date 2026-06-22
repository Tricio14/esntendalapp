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

@SuppressLint("MissingPermission")
class Esp32BleManager(private val context: Context) {

    private val bluetoothManager: BluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private val scanner = bluetoothAdapter?.bluetoothLeScanner
    private var bluetoothGatt: BluetoothGatt? = null

    private val SERVICE_UUID = UUID.fromString("4fafc201-1fb5-459e-8fcc-c5c9c331914b")
    private val CHAR_UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26a8")

    private var isScanning = false
    private val handler = Handler(Looper.getMainLooper())

    // Guardamos o callback para podermos parar a partir da Interface
    private var currentScanCallback: ScanCallback? = null

    // Variáveis para guardar o que a App deve fazer quando o ESP32 responder
    private var wifiSuccessCallback: (() -> Unit)? = null
    private var wifiFailCallback: ((String) -> Unit)? = null

    fun scanForDevice(onDeviceFound: (BluetoothDevice) -> Unit, onScanFailed: () -> Unit) {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            onScanFailed()
            return
        }

        currentScanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device
                val deviceName = device.name ?: ""

                if (deviceName.contains("Estendal", ignoreCase = true) || deviceName.contains("ESP32", ignoreCase = true)) {
                    stopScanning()
                    onDeviceFound(device)
                }
            }
        }

        isScanning = true
        scanner?.startScan(currentScanCallback)
        Log.d("BLE", "A procurar estendais (20s max)...")

        handler.postDelayed({
            if (isScanning) {
                stopScanning()
                onScanFailed()
            }
        }, 20000)
    }

    fun stopScanning() {
        if (isScanning && currentScanCallback != null) {
            scanner?.stopScan(currentScanCallback)
            currentScanCallback = null
            isScanning = false
        }
    }

    fun connectToDevice(device: BluetoothDevice, onConnected: () -> Unit, onFail: () -> Unit) {
        bluetoothGatt = device.connectGatt(context, false, object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    Log.d("BLE", "Ligado ao ESP32! A procurar serviços...")
                    gatt.discoverServices()
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    Log.e("BLE", "Desligado do ESP32.")
                    onFail()
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    // SUBSCREVER PARA RECEBER NOTIFICAÇÕES DO ESP32
                    val service = gatt.getService(SERVICE_UUID)
                    val characteristic = service?.getCharacteristic(CHAR_UUID)

                    if (characteristic != null) {
                        gatt.setCharacteristicNotification(characteristic, true)
                        Log.d("BLE", "À escuta de respostas do ESP32...")
                    }

                    Handler(Looper.getMainLooper()).post { onConnected() }
                } else {
                    onFail()
                }
            }

            // ESTA FUNÇÃO DISPARA QUANDO O ESP32 NOS ENVIA UMA MENSAGEM!
            @Deprecated("Deprecated in Java")
            override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
                if (characteristic.uuid == CHAR_UUID) {
                    val response = characteristic.value.toString(Charsets.UTF_8).trim()
                    Log.d("BLE", "Mensagem recebida do ESP32: $response")

                    Handler(Looper.getMainLooper()).post {
                        if (response == "WIFI_OK") {
                            wifiSuccessCallback?.invoke()
                            clearCallbacks()
                        } else if (response == "WIFI_FAIL") {
                            wifiFailCallback?.invoke("Password incorreta ou rede inexistente.")
                            clearCallbacks()
                        }
                    }
                }
            }
        })
    }

    fun sendWifiCredentials(ssid: String, pass: String, onSuccess: () -> Unit, onFail: (String) -> Unit) {
        val message = "$ssid:$pass"

        // Vai buscar o serviço e a característica (garante que os UUIDs batem certo com os do ESP32)
        val service = bluetoothGatt?.getService(java.util.UUID.fromString("4fafc201-1fb5-459e-8fcc-c5c9c331914b"))
        val characteristic = service?.getCharacteristic(java.util.UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26a8"))

        if (characteristic == null) {
            onFail("Característica de Bluetooth não encontrada no estendal.")
            return
        }

        // Escreve os dados (suporta Androids novos e antigos)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val status = bluetoothGatt?.writeCharacteristic(
                characteristic,
                message.toByteArray(),
                android.bluetooth.BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            )
            if (status == android.bluetooth.BluetoothStatusCodes.SUCCESS) {
                onSuccess() // <--- A MAGIA ESTÁ AQUI! É ISTO QUE DIZ À APP PARA AVANÇAR
            } else {
                onFail("Erro ao comunicar com o hardware.")
            }
        } else {
            characteristic.value = message.toByteArray()
            val success = bluetoothGatt?.writeCharacteristic(characteristic)
            if (success == true) {
                onSuccess() // <--- A MAGIA ESTÁ AQUI (Para Androids mais antigos)
            } else {
                onFail("Erro ao comunicar com o hardware.")
            }
        }
    }


    private fun clearCallbacks() {
        wifiSuccessCallback = null
        wifiFailCallback = null
    }

    fun disconnect() {
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
    }
}