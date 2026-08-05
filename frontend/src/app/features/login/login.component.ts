import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { finalize, switchMap } from 'rxjs';

import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { PasswordModule } from 'primeng/password';
import { SelectButtonModule } from 'primeng/selectbutton';
import { CardModule } from 'primeng/card';
import { ToastModule } from 'primeng/toast';
import { MessageService } from 'primeng/api';

import { UserService } from '../../core/user.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [
    FormsModule,
    ButtonModule,
    InputTextModule,
    PasswordModule,
    SelectButtonModule,
    CardModule,
    ToastModule,
  ],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
})
export class LoginComponent {
  mode: 'login' | 'signup' = 'login';
  username = '';
  password = '';
  role: 'PLAYER' | 'MODERATOR' = 'PLAYER';
  roleOptions = [
    { label: 'Joueur', value: 'PLAYER' },
    { label: 'Modérateur', value: 'MODERATOR' },
  ];
  loading = false;

  constructor(
    private readonly userService: UserService,
    private readonly router: Router,
    private readonly messageService: MessageService,
  ) {}

  submit(): void {
    if (!this.username || !this.password) return;
    this.loading = true;

    if (this.mode === 'login') {
      this.userService
        .login(this.username, this.password)
        .pipe(finalize(() => (this.loading = false)))
        .subscribe({
          next: () => this.router.navigate(['/dashboard']),
          error: () => this.showError('Identifiants invalides'),
        });
    } else {
      // inscription réussie — connecte directement avec les identifiants fournis
      this.userService
        .signup(this.username, this.password, this.role)
        .pipe(
          switchMap(() => this.userService.login(this.username, this.password)),
          finalize(() => (this.loading = false)),
        )
        .subscribe({
          next: () => this.router.navigate(['/dashboard']),
          error: () => this.showError("Échec de l'inscription ou de la connexion"),
        });
    }
  }

  private showError(detail: string): void {
    this.messageService.add({ severity: 'error', summary: 'Erreur', detail });
  }
}
