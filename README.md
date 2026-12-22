# Linhas de Elvas – Notícias

Projecto Android independente do Alerta PROCIV.

## O que inclui nesta primeira base
- Lista de notícias recentes do site.
- Abertura do artigo no navegador.
- Actualização manual e ao iniciar.
- Favoritos durante a sessão da aplicação.
- Verificação automática em segundo plano com WorkManager.
- Notificações locais para artigos novos, sem FCM, OneSignal ou aviso permanente.

## Limitação importante do Android
O WorkManager periódico tem um intervalo mínimo de 15 minutos. O Android decide quando executa o trabalho, podendo atrasá-lo por bateria, Doze ou restrições do fabricante. Não garante execução exacta de 15 minutos nem verificações de 5 minutos.

## Fonte de notícias
A aplicação usa o endpoint público WordPress REST API:
`https://linhasdeelvas.pt/wp-json/wp/v2/posts?per_page=30&_embed`

A disponibilidade e os campos desse endpoint têm de ser confirmados no primeiro teste real. Se o site bloquear ou alterar a API, será necessário adaptar a ligação.

## Compilar no GitHub
1. Criar um repositório novo chamado `LinhasNoticias`.
2. Enviar todos os ficheiros desta pasta para a raiz do repositório.
3. Abrir o separador **Actions** e executar o workflow **Android APK**.
4. Quando terminar com sucesso, abrir a execução e descarregar o artefacto `LinhasNoticias-debug-apk`.

Este código é uma primeira base de desenvolvimento e ainda não foi compilado nem testado num telemóvel.
