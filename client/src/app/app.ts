import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterOutlet, Router } from '@angular/router';
import { MailFormComponent } from './components/mail-form/mail-form';
import { AuthService } from './core/services/auth.service';
import {PaginationBarComponent} from './components/pagination-bar/pagination-bar';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, MailFormComponent, PaginationBarComponent],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App implements OnInit {
  protected readonly title = signal('client');

  private authService = inject(AuthService);
  private router = inject(Router);

  ngOnInit(): void {
    if (!this.authService.isLoggedIn()) {
      this.authService.logout();
      this.router.navigate(['/login']);
    }
  }
}
