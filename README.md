# 2025-2-proj-final-book-date

## Como rodar o projeto

### Passo 1: Configuração do Google Books
1. Clone o repositório.
2. Crie uma API Key na [Google Cloud Console](https://console.cloud.google.com/) habilitando a **Books API**.
3. Abra o arquivo `local.properties` na raiz do projeto.
4. Adicione sua chave:
   ```properties
   GOOGLE_BOOKS_API_KEY=SuaChaveAqui

### Passo 2: Configuração do Firebase (Obrigatório)
Este projeto utiliza Firebase para Autenticação. Como o arquivo de configuração é sensível, ele não está incluído no repositório.

1. Acesse o Firebase Console.
2. Crie um novo projeto.
3. Adicione um app Android ao projeto com o seguinte pacote: "com.example.bookdate"
4. Baixe o arquivo google-services.json.
5. Mova este arquivo para dentro da pasta app/ do projeto (o caminho final será app/google-services.json).
6. No console do Firebase, vá em Criação (Build) > Authentication.
7. Clique em Vamos começar e ative o provedor de login: Email/Senha.