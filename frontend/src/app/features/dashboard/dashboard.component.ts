import { Component, OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { concatMap, finalize, from, tap } from 'rxjs';

import { TableModule } from 'primeng/table';
import { ButtonModule } from 'primeng/button';
import { TagModule } from 'primeng/tag';
import { ToastModule } from 'primeng/toast';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { CardModule } from 'primeng/card';
import { InputTextModule } from 'primeng/inputtext';
import { SelectModule } from 'primeng/select';
import { ConfirmationService, MessageService } from 'primeng/api';

import { BanRequest, EnrichedAlert, PilotageApi } from '../../core/pilotage.api';
import { IngestionApi } from '../../core/ingestion.api';
import { UserService } from '../../core/user.service';

type Scenario = 'NORMAL' | 'KNIFE_RANGE' | 'SPEED_HACK' | 'WALLBANG' | 'AIMBOT';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    TableModule,
    ButtonModule,
    TagModule,
    ToastModule,
    ConfirmDialogModule,
    DatePipe,
    FormsModule,
    CardModule,
    InputTextModule,
    SelectModule,
  ],
  providers: [ConfirmationService],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss',
})
export class DashboardComponent implements OnInit {
  alerts: EnrichedAlert[] = [];
  loading = false;

  // formulaire "simuler un log" — démontre le flux Ingestion → Kafka → Detection en direct
  simPlayerId = '1';
  simScenario: Scenario = 'KNIFE_RANGE';
  scenarioOptions: { label: string; value: Scenario }[] = [
    { label: 'Kill normal (aucune alerte)', value: 'NORMAL' },
    { label: 'Couteau à distance impossible', value: 'KNIFE_RANGE' },
    { label: 'Vitesse de déplacement impossible (speed hack)', value: 'SPEED_HACK' },
    { label: 'Kill sans ligne de vue (wallbang)', value: 'WALLBANG' },
    { label: 'Ratio de headshots suspect (aimbot — 10 tirs)', value: 'AIMBOT' },
  ];
  sending = false;

  constructor(
    private readonly pilotageApi: PilotageApi,
    private readonly ingestionApi: IngestionApi,
    private readonly confirmationService: ConfirmationService,
    private readonly messageService: MessageService,
    readonly userService: UserService,
    private readonly router: Router,
  ) {}

  ngOnInit(): void {
    this.loadAlerts();
  }

  loadAlerts(): void {
    this.loading = true;
    this.pilotageApi
      .getAlerts()
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: (alerts) => (this.alerts = alerts),
        error: () => {
          this.messageService.add({
            severity: 'error',
            summary: 'Erreur',
            detail: 'Impossible de charger les alertes',
          });
        },
      });
  }

  sendSimulatedLog(): void {
    this.sending = true;
    const metadataBatch = this.buildMetadataBatch(this.simScenario);

    from(metadataBatch)
      .pipe(
        concatMap((metadata) =>
          this.ingestionApi.sendLog({
            source: 'demo-frontend',
            playerId: this.simPlayerId,
            action: 'KILL',
            metadata,
          }),
        ),
        tap({
          error: () => (this.sending = false),
        }),
      )
      .subscribe({
        complete: () => {
          this.messageService.add({
            severity: 'info',
            summary: `${metadataBatch.length} log(s) envoyé(s)`,
            detail: 'Passage par Kafka → Detection en cours, actualisation dans 1.5s...',
          });
          setTimeout(() => {
            this.loadAlerts();
            this.sending = false;
          }, 1500);
        },
      });
  }

  // Les seuils métier ci-dessous (ex. fenêtre de 10 tirs pour AIMBOT) sont dupliqués depuis
  // DetectionService.java (voir HEADSHOT_WINDOW_SIZE et les autres constantes de règles). Pas de
  // synchronisation automatique — si ces valeurs changent côté DetectionService, penser à les
  // reporter ici pour que la démo reste cohérente avec le comportement réel de détection.
  private buildMetadataBatch(scenario: Scenario): string[] {
    switch (scenario) {
      case 'NORMAL':
        return ['weapon:RIFLE,distance:80'];
      case 'KNIFE_RANGE':
        return ['weapon:KNIFE,distance:50'];
      case 'SPEED_HACK':
        return ['speed:25'];
      case 'WALLBANG':
        return ['weapon:RIFLE,distance:80,lineOfSight:false'];
      case 'AIMBOT':
        // La règle regarde une fenêtre glissante de 10 tirs — on en envoie 10 d'un coup pour la remplir
        return Array.from({ length: 10 }, () => 'weapon:RIFLE,distance:80,headshot:true');
    }
  }

  confirmBan(alert: EnrichedAlert): void {
    if (alert.playerId === null || alert.playerId === undefined) return;

    this.confirmationService.confirm({
      message: `Bannir ${alert.playerName} ? Motif : ${alert.message}`,
      header: 'Confirmer le ban',
      icon: 'pi pi-exclamation-triangle',
      acceptLabel: 'Bannir',
      rejectLabel: 'Annuler',
      accept: () => this.ban(alert),
    });
  }

  private ban(alert: EnrichedAlert): void {
    if (alert.playerId === null || alert.playerId === undefined) return;

    const admin = this.userService.currentUser?.username ?? 'unknown';
    const request: BanRequest = { playerId: alert.playerId, reason: alert.message, adminUsername: admin };
    this.pilotageApi.banPlayer(request).subscribe({
      next: () => {
        this.messageService.add({ severity: 'success', summary: 'Banni', detail: `${alert.playerName} a été banni` });
      },
      error: () => {
        this.messageService.add({
          severity: 'error',
          summary: 'Erreur',
          detail: `Impossible de bannir ${alert.playerName}`,
        });
      },
    });
  }

  logout(): void {
    this.userService.logout();
    this.router.navigate(['/login']);
  }

  severityFor(level: string): 'danger' | 'warn' | 'info' {
    if (level === 'CRITICAL') return 'danger';
    if (level === 'WARNING') return 'warn';
    return 'info';
  }
}
