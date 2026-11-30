import { Component, ChangeDetectorRef, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { MailService } from '../../core/services/mail.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.css'
})
export class LoginPage {
  private authService = inject(AuthService);
  private mailService = inject(MailService);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  email = '';
  password = '';

  loading = false;
  errorMessage = '';
  successMessage = '';

  onSubmit(): void {
    if (this.loading) {
      return;
    }

    this.errorMessage = '';
    this.successMessage = '';
    this.loading = true;
    this.cdr.detectChanges();

    this.authService.login({
      email: this.email,
      password: this.password
    }).subscribe({
      next: () => {
        this.successMessage = 'Login erfolgreich. Daten werden geladen...';

        this.mailService.preloadAllFolders().subscribe({
          next: () => {
            this.loading = false;
            this.cdr.detectChanges();
            void this.router.navigate(['/inbox']);
          },
          error: () => {
            this.loading = false;
            this.cdr.detectChanges();
            void this.router.navigate(['/inbox']);
          }
        });
      },
      error: (error: { status?: number }) => {
        this.loading = false;

        if (error.status === 0) {
          this.errorMessage = 'Request fehlgeschlagen. Wahrscheinlich CORS oder Server nicht erreichbar.';
          this.cdr.detectChanges();
          return;
        }

        if (error.status === 401) {
          this.errorMessage = 'Ungültige Zugangsdaten.';
          this.cdr.detectChanges();
          return;
        }

        this.errorMessage = 'Login fehlgeschlagen.';
        this.cdr.detectChanges();
      }
    });
  }
}
