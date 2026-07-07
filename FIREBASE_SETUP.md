# Configuração Firebase Auth

O app já possui tela de login, `AuthViewModel` e repositório Firebase Auth para e-mail/senha.

Para ativar em runtime:

1. Crie um projeto no Firebase Console.
2. Registre o app Android com o package:
   `com.project.equilibra`
3. Baixe o arquivo `google-services.json`.
4. Coloque o arquivo em:
   `app/google-services.json`
5. Use `app/google-services.example.json` apenas como referência de estrutura.
6. Ative o provider **Email/Password** em Authentication > Sign-in method.
7. Aplique o plugin Google Services no Gradle do app:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}
```

O arquivo real `app/google-services.json` fica ignorado pelo Git para evitar publicar identificadores do projeto Firebase.

Sem esse arquivo e plugin, o app mantém a tela de login, mas exibe uma mensagem informando que o Firebase ainda não foi configurado.
