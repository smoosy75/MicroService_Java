// Environnement de développement — matche docker-compose.yml (accès depuis le navigateur, hors du réseau Docker)
export const environment = {
  production: false,
  profilApi: 'http://localhost:8080',
  pilotageApi: 'http://localhost:8081',
  ingestionApi: 'http://localhost:8082',
};
