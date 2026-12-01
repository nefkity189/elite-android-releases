# Protocolo FITPRO (Beken / Xiaofengkj)

APK analisado: `cn.xiaofengkj.fitpro` (FITPRO), `C:\Users\rodri\Downloads\fitPRO\resources\base.apk`
Data da análise: 30/11/2026

## Transporte BLE

| Serviço | Característica | Função | Evidência |
|---|---|---|---|
| `6e400001-b5a3-f393-e0a9-e50e24dcca9d` | `6e400002-b5a3-f393-e0a9-e50e24dcca9d` | Write (envio de comandos) | `xfkj.fitpro.bluetooth.Profile.uartWriteCharacteristicUUID` |
| `6e400001-b5a3-f393-e0a9-e50e24dcca9d` | `6e400003-b5a3-f393-e0a9-e50e24dcca9d` | Notify (recebimento de dados) | `xfkj.fitpro.bluetooth.Profile.uartNotifyCharacteristicUUID` |
| `0000180f-0000-1000-8000-00805f9b34fb` | `00002a19-0000-1000-8000-00805f9b34fb` | Read (bateria) | `com.beken.beken_ota.ble2.Profile.batteryCharacteristicUUID` |

**Importante:** O sufixo do UUID é `...dcca9d` (não `...dcca9f` como no HryFine). Isso diferencia o protocolo FITPRO/Beken do protocolo HryFine/TF2.

## Quadro

Formato de quadro de dados (notificação recebida):

```
Byte 0:  0xCD (205) — cabeçalho (DataPackagHead)
Byte 1:  0x00      — versão
Byte 2:  N         — tamanho do payload restante
Byte 3:  CMD       — comando (1 byte)
Byte 4:  KEY       — chave/subcomando (1 byte)
Byte 5-6: VAL_HI VAL_LO — valor da chave (2 bytes, little-endian)
Byte 7+: PAYLOAD   — dados
```

Formato de ACK:
```
Byte 0:  0xDC (220) — cabeçalho ACK (DataPackagAck)
Byte 1:  0x00      — versão
Byte 2:  N         — tamanho
Byte 3:  CMD       — comando ACK
Byte 4:  KEY       — chave ACK
```

Exemplo de quadro de sincronização de tempo (do `MyBluetoothMannager`):
`CD 00 10 12 01 11 00 0B 01 00 E8 AE B8 E6 9C 9D E4 BC 9F`
- CMD=0x12 (18=Setting), KEY=0x01 (1=SyncTime), valor=0x0011 (17), payload=timestamp

**Não foi encontrado checksum/CRC no protocolo FITPRO.** Diferente do HryFine que tem soma de bytes no byte[3].

## Comandos

| Comando | Chave | Função | Bytes | Evidência |
|---|---|---|---|---|
| 18 (Setting) | 1 | Sincronizar tempo | `CD 00 ... 12 01 ...` | `SDKCmdMannager.synchronTime()` |
| 18 (Setting) | 13 | Ligar/desligar HR | `CD 00 ... 12 0D ...` | `PBSmartBandCommandIdSettingKeyHeartRateSwitch` |
| 18 (Setting) | 22 | HR automático | `CD 00 ... 12 16 ...` | `PBSmartBandCommandIdSettingKeyHeartAuto` |
| 21 (Sport) | 4 | Receber batimento | `CD 00 ... 15 04 ...` | `PBSmartBandCommandIdSportKeyHeartRateRecive` |
| 21 (Sport) | 2 | Dados esportivos | `CD 00 ... 15 02 ...` | `PBSmartBandCommandIdSportKeySportDataRecive` |
| 21 (Sport) | 14 | Dados diários | `CD 00 ... 15 0E ...` | `PBSmartBandCommandIdMeasureKeyDayDataRecive` |

Não encontrado: comando específico de "pedir batimento agora" (o app usa `SendData.getTurnOnRealTimeStep()` para ativar coleta contínua).

## Modo de leitura

**Por solicitação (on-demand).** O app envia comandos para ativar a coleta de HR e o relógio responde com notificações BLE contendo o valor. O `HeartMeasureBusiness` inicia uma medição de 60s (`CountDownTimerUtils.setMillisInFuture(60000L)`), durante a qual o relógio envia dados.

## Campo de batimento

No quadro com CMD=21, KEY=4, o valor do batimento está na posição 8 do `resultValue` (payload), como um byte unsigned (0-255).

Evidência: `BaseReceiveData.Sport(4)` → extrai `resultValue[8]` como BPM.

## Tabela de modelos

| Modelo / prefixo | Serviço usado | Versão do protocolo | Evidência | Status |
|---|---|---|---|---|
| FITPRO (Beken) | `6e400001-...-9d` | Beken v1 (CD/DC) | `com.beken.beken_ota.ble2.Profile` | Estático |
| Telink | `00010203-0405-0607-0809-0a0b0c0d1912` | Telink OTA | `Profile.tlinkOTAServiceCharacUUID` | Estático |
| Jieli (JL) | `0000ffff-0000-1000-8000-00805f9b34fb` | JL OTA | `Profile.LYOTAServiceUUID` | Estático |

## Pontos em aberto

- O app suporta múltiplos chips (Beken, Telink, Jieli) — o UUID principal é o mesmo (`...dcca9d`) mas o firmware pode variar.
- Não há checksum no protocolo Beken (diferente do HryFine que tem soma de bytes).
- O campo de batimento é 1 byte (0-255), sem validação de faixa no app oficial.
- Não foi encontrado campo de data/hora no quadro de HR (ao contrário do HryFine que tem data completa).
