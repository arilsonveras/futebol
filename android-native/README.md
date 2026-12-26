# Futebol da Polícia Penal — Android nativo

Aplicativo Android nativo em Kotlin + Jetpack Compose. O projeto web continua preservado na raiz do repositório; este app fica isolado em `android-native/`.

## Requisitos

- Android Studio atualizado
- JDK 17
- Android SDK Platform 36
- Gradle 8.13 ou compatível com Android Gradle Plugin 8.13.2

## Configuração do Supabase

Crie `android-native/local.properties` (não envie esse arquivo ao Git) com:

```properties
SUPABASE_URL=https://cinypeixbvykdheurjif.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_fDFg9T_G2heaiwezmCQgrg_YPYmgxKF
```

A chave publishable já está configurada como valor padrão no Gradle e pode ser sobrescrita no arquivo local. Ela é própria para clientes públicos; nunca use a chave `service_role` ou uma chave secreta no aplicativo. As permissões continuam sendo controladas pelo Auth e pelas políticas RLS do Supabase.

## Abrir no Android Studio

1. Clone o repositório.
2. No Android Studio, escolha **Open** e selecione a pasta `android-native`.
3. Configure o arquivo `local.properties` como indicado acima.
4. Aguarde a sincronização do Gradle.
5. Execute no emulador ou em um aparelho Android com depuração USB habilitada.

## Login

- Jogador: CPF com 11 dígitos; o app usa o mesmo identificador de autenticação já adotado pelo site: `CPF@jogadores.futebolpoliciapenal.app`, com o CPF também como senha.
- Administrador: e-mail e senha já cadastrados no Supabase.

## Próximas etapas de desenvolvimento

A primeira entrega estabelece o projeto Android, tema nativo, configuração segura por arquivo local e autenticação compatível com o site. Em seguida serão implementadas as telas nativas de Partidas, Jogos e Times, Jogadores, Ranking, presença, sorteio, cronômetro, fila de partidas, fotos e administração. Cada operação continuará usando as tabelas e funções existentes do Supabase, respeitando as políticas RLS.


## Verificação automática

O GitHub Actions executa `gradle -p android-native assembleDebug` a cada alteração no projeto Android. O APK de depuração é gerado em `android-native/app/build/outputs/apk/debug/` durante a execução do workflow.
