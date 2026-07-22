import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';

import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { PasswordModule } from 'primeng/password';
import { SelectButtonModule } from 'primeng/selectbutton';
import { CardModule } from 'primeng/card';

import { UserService } from '../../core/user.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, ButtonModule, InputTextModule, PasswordModule, SelectButtonModule, CardModule],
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
  ) {}

  submit(): void {
    if (!this.username || !this.password) return;
    this.loading = true;

    if (this.mode === 'login') {
      this.userService.login(this.username, this.password).subscribe({
        next: () => this.router.navigate(['/dashboard']),
        complete: () => (this.loading = false),
        error: () => (this.loading = false),
      });
    } else {
      this.userService.signup(this.username, this.password, this.role).subscribe({
        next: () => {
          // inscription réussie — connecte directement avec les identifiants fournis
          this.userService.login(this.username, this.password).subscribe({
            next: () => this.router.navigate(['/dashboard']),
            complete: () => (this.loading = false),
          });
        },
        error: () => (this.loading = false),
      });
    }
  }
}
