Link do vídeo de apresentação: https://youtu.be/oQ8urVtaQ1w

# BookDate 📚💘

BookDate é um app de relacionamento para pessoas que gostam de ler. A ideia é simples: você escolhe seus livros favoritos, o app entende seus gostos literários e te apresenta pessoas com afinidade — aí é só dar match e começar a conversa.

## Propósito

Conectar pessoas através de livros e preferências literárias, criando matches mais “naturais” com base em gostos em comum.


## Público-alvo

- Leitores que querem conhecer pessoas com interesses parecidos
- Pessoas que preferem conversas começando por um tema (livros) em vez de “oi, tudo bem?”
- Usuários que querem uma experiência rápida e direta (swipe + favoritos + match)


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


## Funcionalidades principais

### 1) Tela de Swipe (Descobrir Matches)
Onde você encontra pessoas sugeridas com base nos seus gostos.

**O que você faz aqui**
- Ver cards de possíveis matches
- Deslizar para:
  - **Direita**: curtir
  - **Esquerda**: rejeitar

**Regras importantes**
- A tela pode ficar **bloqueada** se o perfil estiver incompleto ou se você tiver poucos livros favoritos.
- Pessoas já vistas (swipadas) **não aparecem de novo**.

---

### 2) Tela de Bestsellers / Explorar Livros
Onde você encontra livros (bestsellers/recomendações e pesquisa) para montar seus favoritos.

**O que você faz aqui**
- Pesquisar livros pelo nome/tema
- Receber recomendações aleatórias (quando abre a tela)
- Abrir detalhes do livro
- Adicionar/remover livros dos favoritos

---

### 3) Tela de Matches do Usuário
Lista com seus matches confirmados.

**O que você faz aqui**
- Ver quem deu match com você
- Acessar as informações do match (nome/idade e contato)
- Remover um match caso queira (com confirmação)

---

### 4) Tela de Livros Favoritos (“Meus Livros”)
Sua lista pessoal de livros escolhidos.

**O que você faz aqui**
- Ver seus livros favoritados
- Remover um livro dos favoritos (com confirmação)
- Abrir detalhes de um livro favoritado

---

## Outras funcionalidades

### Perfil do usuário (via Drawer)
Você pode editar seu perfil para melhorar a qualidade dos matches.

**Você pode ajustar**
- Nome e bio
- Foto (galeria ou câmera)
- Gênero e preferência
- CEP e endereço (busca automática pelo CEP)
- Distância máxima para sugestões

---

### Login, Cadastro e Recuperação de Senha
O app possui fluxo completo de autenticação:

- **Cadastro** com e-mail e senha
- **Login** com e-mail e senha
- **Login com Google**
- **Esqueci minha senha** (envio de e-mail de recuperação)

---

### Logout
Disponível pela Toolbar e/ou Drawer.

Ao sair:
- A conta é deslogada
- Os dados locais do app são limpos (para garantir privacidade)

---

## Como usar (passo a passo rápido)

1. **Abra o app**
   - Se já estiver logado, entra direto no app.
   - Se não estiver, vai para a tela de boas-vindas e depois login.

2. **Crie sua conta ou faça login**
   - Pode ser com e-mail/senha ou Google.

3. **Complete seu perfil**
   - Vá no menu (drawer) e preencha os campos principais.
   - Adicione uma foto, bio e preferências.

4. **Escolha seus livros favoritos**
   - Vá na tela de Bestsellers/Explorar Livros.
   - Favorite pelo menos alguns livros.

5. **Comece a dar swipe**
   - Agora a tela de matches fica liberada.
   - Curta ou rejeite pessoas sugeridas.

6. **Veja seus matches**
   - Acesse a tela de Matches para ver quem combinou com você
   - Inicie o contato

7. **Gerencie seus favoritos**
   - Em “Meus Livros”, remova ou revise seus favoritos quando quiser.

---

## Particularidades do app

- O app prioriza afinidade baseada em **gêneros literários**.
- A experiência de swipe pode ser bloqueada caso:
  - perfil esteja incompleto
  - o usuário tenha poucos livros favoritos
- O usuário não fica vendo as mesmas pessoas repetidas: swipes são registrados.


## Navegação (visão geral)

- **Bottom Navigation**
  - Swipe / Descobrir
  - Matches
  - Meus livros

- **Drawer**
  - Perfil
  - Bestsellers / Explorar
  - Logout

## Testes Unitários

Execute na raiz do projeto:

```bash
./gradlew :app:testDebugUnitTest
```

Para vizualizar o relatório em html acesse o arquivo `app/build/reports/tests/testDebugUnitTest/index.html`
