import { Component, OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router } from '@angular/router';

import { TableModule } from 'primeng/table';
import { ButtonModule } from 'primeng/button';
import { TagModule } from 'primeng/tag';
import { ToastModule } from 'primeng/toast';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { ConfirmationService, MessageService } from 'primeng/api';

import { EnrichedAlert, PilotageApi } from '../../core/pilotage.api';
import { UserService } from '../../core/user.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [TableModule, ButtonModule, TagModule, ToastModule, ConfirmDialogModule, DatePipe],
  providers: [ConfirmationService],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss',
})
export class DashboardComponent implements OnInit {
  alerts: EnrichedAlert[] = [];
  loading = false;

  constructor(
    private readonly pilotageApi: PilotageApi,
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
    this.pilotageApi.getAlerts().subscribe({
      next: (alerts) => {
        this.alerts = alerts;
        this.loading = false;
      },
      error: () => (this.loading = false),
    });
  }

  confirmBan(alert: EnrichedAlert): void {
    if (!alert.playerId) return;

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
    const admin = this.userService.currentUser?.username ?? 'unknown';
    this.pilotageApi.banPlayer(alert.playerId!, alert.message, admin).subscribe({
      next: () => {
        this.messageService.add({ severity: 'success', summary: 'Banni', detail: `${alert.playerName} a été banni` });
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
