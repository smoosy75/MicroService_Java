import { environment } from '../../environments/environment';

// URLs des microservices — point de vérité unique, source réelle des valeurs = src/environments/environment*.ts
// (fileReplacements dans angular.json bascule sur environment.prod.ts en build de production)
export const PROFIL_API = environment.profilApi;
export const PILOTAGE_API = environment.pilotageApi;
export const INGESTION_API = environment.ingestionApi;
