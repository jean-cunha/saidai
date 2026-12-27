# Saidaí

App Android que põe limite no Instagram, no TikTok e em qualquer outro app que rouba o seu dia. Quando o tempo acaba, uma placa de saída cobre a tela.

<p>
  <img src="docs/hoje.png" width="230" alt="Tela Hoje: uso do dia e quanto resta de cada app">
  <img src="docs/bloqueio.png" width="230" alt="Placa de bloqueio com a contagem até liberar">
  <img src="docs/momentos.png" width="230" alt="Tela Momentos: horários com limite próprio">
  <img src="docs/sites.png" width="230" alt="Tela Sites: bloqueio de conteúdo adulto, do site do app e lista própria">
  <img src="docs/programar.png" width="230" alt="Desafio: completar um código">
</p>

## O que faz

- **Ciclo, teto do dia ou os dois.** Por exemplo: 20 min de uso, 1h de pausa e no máximo 1h por dia. Só o ciclo de 20/60 ainda deixaria passar 4h por dia, e o app mostra essa conta na hora de escolher.
- **Momentos.** Horários com regra própria, como ao acordar, estudo, pausa e noite. Cada um bloqueia tudo ou libera alguns minutos.
- **Foguinho do TikTok.** Das 23h50 à 0h o TikTok abre sempre, mesmo com a cota estourada, e esse tempo não gasta cota. O horário pode ser mudado.
- **Bloqueio de sites.** Conteúdo adulto, uma lista sua e o site do app que estiver bloqueado, em qualquer navegador. Desligar custa um desafio.
- **Furar custa caro.** Para ganhar 5 minutos é preciso esperar (2, 4 e 8 min), fazer contas (5, 10 e 15) ou resolver problemas de programação (2, 3 e 4), no máximo 3 vezes por app a cada dia. Com algo bloqueado, mudar as regras também exige um desafio.
- **4.150 problemas de programação** em Java, Python, JavaScript, C e SQL, em 3 níveis. São variações de 181 modelos, e nenhum se repete até acabarem os do nível.
- **Dados só no aparelho.** A internet serve apenas para repassar ao DNS da rede as perguntas que o filtro deixa passar.

## Situação

| Etapa | Estado |
| --- | --- |
| 1. Limites, momentos, foguinho e tela de bloqueio | Pronta |
| 2. Bloqueio de sites e problemas de programação | Pronta para teste em aparelho |
| 3. Trava de desinstalação, com senha opcional ou espera de 24h | A fazer |
| 4. Trava forte opcional, ativada pelo computador | A fazer |

Limites conhecidos desta etapa:

- Ainda dá para desinstalar, forçar a parada, limpar os dados ou tirar as permissões do app.
- Adiantar a data do celular renova a cota.
- O filtro de sites não funciona junto com outra VPN nem com um DNS particular fixo, e pode ser desligado pelas configurações do Android.
- Um app que fale direto com um servidor de DNS próprio, por número de IP, escapa do filtro.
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
Pergunta de DNS -> FiltroService -> ListaDeSites -> "não existe" ou DNS da rede
```

| Pacote | Responsabilidade |
| --- | --- |
| `nucleo` | As regras, em Java puro, sem Android. |
| `dados` | Leitura dos eventos de uso e gravação em JSON. `Controle` é a porta de entrada. |
| `monitor` | `MonitorService` confere o app aberto uma vez por segundo com a tela ligada. `FiltroService` é a VPN local que recebe só as perguntas de DNS. |
| `tela` | Telas em XML com ViewBinding e Material 3. |

O tempo é contado pelo horário dos eventos do Android, não por um cronômetro. Se o sistema matar o serviço, o intervalo perdido entra na conta quando ele voltar.

### Problemas de programação

`ferramentas/problemas` tem os modelos e o gerador. Nenhum gabarito é escrito à mão: cada código roda na linguagem de verdade, e a resposta é o que ele mostrou. Nos de múltipla escolha, todas as opções rodam, e só a certa pode dar o resultado pedido. Para criar mais, acrescente um modelo e rode `python3 gerar.py`.

## Desenvolver

JDK 17 ou mais novo e Android SDK 37.

```
./gradlew testDebugUnitTest   # testes; as telas saem em app/build/telas
./gradlew lintDebug
./gradlew assembleDebug
```

Lista de sites adultos do projeto [StevenBlack/hosts](https://github.com/StevenBlack/hosts), sob a licença MIT ([texto](docs/LICENCA-LISTA-STEVENBLACK.txt)). Para atualizar, rode `python3 ferramentas/sites/gerar.py`.

Fonte [Overpass](https://github.com/RedHatOfficial/Overpass), sob a licença OFL ([texto](docs/LICENCA-FONTE-OVERPASS.txt)).
