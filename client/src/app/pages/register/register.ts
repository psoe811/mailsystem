import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './register.html',
  styleUrl: './register.css'
})
export class RegisterPage {
  private authService = inject(AuthService);
  private router = inject(Router);

  email = '';
  password = '';

  loading = false;
  errorMessage = '';
  successMessage = '';

  onSubmit(): void {
    this.errorMessage = '';
    this.successMessage = '';
    this.loading = true;

    this.authService.register({
      email: this.email,
      password: this.password
    }).subscribe({
      next: () => {
        this.loading = false;
        this.successMessage = 'Registrierung erfolgreich. Du kannst dich jetzt einloggen.';
        this.router.navigate(['/login']);
      },
      error: (error: { status?: number }) => {
        this.loading = false;

        if (error.status === 409) {
          this.errorMessage = 'Diese E-Mail existiert bereits.';
          return;
        }

        this.errorMessage = 'Registrierung fehlgeschlagen.';
      }
    });
  }
}
