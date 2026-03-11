import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { MailService } from '../../core/services/mail.service';
import { ComposeDialogService } from '../../core/services/compose-dialog.service';
import { MailFormComponent } from '../mail-form/mail-form';

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.css'
})
export class SidebarComponent {
  private authService = inject(AuthService);
  private mailService = inject(MailService);
  private router = inject(Router);
  private composeDialogService = inject(ComposeDialogService);

  showLogoutDialog = false;

  openComposeDialog(): void {
    this.composeDialogService.openNew();
  }

  openLogoutDialog(): void {
    this.showLogoutDialog = true;
  }

  closeLogoutDialog(): void {
    this.showLogoutDialog = false;
  }

  confirmLogout(): void {
    this.authService.logout();
    this.mailService.clearCache();
    this.showLogoutDialog = false;
    this.router.navigate(['/login']);
  }

  showProfileMenu = false;

  toggleProfileMenu(): void {
    this.showProfileMenu = !this.showProfileMenu;
  }

  getUserEmail(): string {
    return this.authService.getUserEmailFromToken() || 'user@mail.com';
  }

  getUserInitial(): string {
    const email = this.getUserEmail();
    return email.length > 0 ? email.charAt(0).toUpperCase() : 'U';
  }
}
