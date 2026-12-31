# Confia ou Não para Android (versão de teste 0.1)

Lê notificações de apps de conversa e avisa quando há sinal de golpe. Tudo dentro do celular, sem permissão de internet.

## Gerar o instalador
Suba esta pasta em um repositório do GitHub. Em **Actions > Gerar APK de teste**, espere terminar e baixe `confia-teste`. Também abre no Android Studio.

## Instalar
O APK de teste não é registrado no Google. No Brasil, instale por cabo (`adb install app-debug.apk`) ou pelo fluxo avançado do Android, que tem espera de 24 horas. Em alguns aparelhos, libere **Informações do app > menu > Permitir configurações restritas** antes de dar acesso às notificações.

## O que ele não faz
- Não lê conversa silenciada, conversa aberta, foto, áudio nem PDF.
- Não sabe quem é o dono de uma chave Pix ou de um boleto.
- Não funciona assim no iPhone.

## Regras
`node gera-regras.mjs caminho/regras.js` atualiza as regras a partir do app web. Teste: veja o passo "Testar o motor" em `.github/workflows/apk.yml`.
