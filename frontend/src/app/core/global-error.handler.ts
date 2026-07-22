import { ErrorHandler, Injectable, NgZone, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';

import { MessageService } from 'primeng/api';

/**
 * Intercepte toutes les erreurs (JS ou HTTP) et affiche un toast — évite le try/catch
 * répété à chaque appel API. Pattern repris d'acted-front (interceptors/global-error.interceptor.ts).
 */
@Injectable()
export class GlobalErrorHandler implements ErrorHandler {
  private readonly messageService = inject(MessageService);
  private readonly zone = inject(NgZone);

  handleError(error: unknown): void {
    this.zone.run(() => {
      this.messageService.add({ severity: 'error', summary: 'Erreur', detail: this.getMessage(error) });
    });
    console.error(error);
  }

  private getMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      if (error.status === 0) return 'Impossible de contacter le service';
      if (error.status === 401) return 'Identifiants invalides';
      if (error.status === 403) return 'Action non autorisée pour ton rôle';
      if (typeof error.error === 'object' && error.error?.error) return error.error.error;
      return `Erreur serveur (${error.status})`;
    }
    if (error instanceof Error) return error.message;
    return 'Erreur inconnue';
  }
}
