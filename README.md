# Saidaí

App Android que põe limite no Instagram, no TikTok e em qualquer outro app que rouba o seu dia. Quando o tempo acaba, uma placa de saída cobre a tela.

<p>
  <img src="docs/hoje.png" width="230" alt="Tela Hoje: uso do dia e quanto resta de cada app">
  <img src="docs/bloqueio.png" width="230" alt="Placa de bloqueio com a contagem até liberar">
  <img src="docs/momentos.png" width="230" alt="Tela Momentos: horários com limite próprio">
</p>

## O que faz

- **Ciclo, teto do dia ou os dois.** Por exemplo: 20 min de uso, 1h de pausa e no máximo 1h por dia. Só o ciclo de 20/60 ainda deixaria passar 4h por dia, e o app mostra essa conta na hora de escolher.
- **Momentos.** Horários com regra própria, como ao acordar, estudo, pausa e noite. Cada um bloqueia tudo ou libera alguns minutos.
- **Foguinho do TikTok.** Das 23h50 à 0h o TikTok abre sempre, mesmo com a cota estourada, e esse tempo não gasta cota. O horário pode ser mudado.
- **Furar custa caro.** Para ganhar 5 minutos é preciso esperar (2, 4 e 8 min) ou resolver contas (5, 10 e 15), no máximo 3 vezes por app a cada dia. Com algo bloqueado, mudar as regras também exige um desafio.
- **Dados só no aparelho.** O app nem pede acesso à internet.

## Situação

| Etapa | Estado |
| --- | --- |
| 1. Limites, momentos, foguinho e tela de bloqueio | Pronta para teste em aparelho |
| 2. Bloqueio de sites | A fazer |
| 3. Trava de desinstalação, com senha opcional ou espera de 24h | A fazer |
| 4. Trava forte opcional, ativada pelo computador | A fazer |

Limites conhecidos desta etapa:

- Ainda dá para desinstalar, forçar a parada, limpar os dados ou tirar as permissões do app.
- Adiantar a data do celular renova a cota.
- Vídeo em janela flutuante (picture-in-picture) não conta como uso.

## Instalar

Precisa de Android 9 ou mais novo.

1. No celular, ative as Opções do desenvolvedor e a Depuração USB. Em Samsung, desligue o Bloqueador Automático durante a instalação.
2. Ligue o celular ao computador e rode `./gradlew installDebug`, ou aperte Run no Android Studio.
3. Abra o Saidaí, vá em **Ajustes** e libere as quatro permissões.
4. Se a chave de alguma permissão aparecer apagada, abra as informações do app, toque em ⋮ e escolha **Permitir configurações restritas**.

No Brasil, desde 30 de setembro de 2026, instalar pelo APK um app sem registro no Google exige o [fluxo avançado do Android ou o ADB](https://developer.android.com/developer-verification/guides). O caminho acima usa o ADB.

## Como funciona

```
Android (UsageEvents) -> Rastreador -> Motor -> MonitorService -> BloqueioActivity
```

| Pacote | Responsabilidade |
| --- | --- |
| `nucleo` | As regras, em Java puro, sem Android. |
| `dados` | Leitura dos eventos de uso e gravação em JSON. `Controle` é a porta de entrada. |
| `monitor` | Serviço que confere o app aberto uma vez por segundo com a tela ligada. |
| `tela` | Telas em XML com ViewBinding e Material 3. |

O tempo é contado pelo horário dos eventos do Android, não por um cronômetro. Se o sistema matar o serviço, o intervalo perdido entra na conta quando ele voltar.

## Desenvolver

JDK 17 ou mais novo e Android SDK 37.

```
./gradlew testDebugUnitTest   # testes; as telas saem em app/build/telas
./gradlew lintDebug
./gradlew assembleDebug
```

Fonte [Overpass](https://github.com/RedHatOfficial/Overpass), sob a licença OFL ([texto](docs/LICENCA-FONTE-OVERPASS.txt)).
