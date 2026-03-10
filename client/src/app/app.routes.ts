import { Routes } from '@angular/router';
import { LoginPage } from './pages/login/login';
import { InboxPage } from './pages/inbox/inbox';
import { SentPage } from './pages/sent/sent';
import { DraftsPage } from './pages/drafts/drafts';
import { ProfilePage } from './pages/profile/profile';
import { RegisterPage } from './pages/register/register';
import { MailDetailPage } from './pages/maildetail/maildetail';

export const routes: Routes = [
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  { path: 'login', component: LoginPage },
  { path: 'register', component: RegisterPage },
  { path: 'inbox', component: InboxPage },
  { path: 'sent', component: SentPage },
  { path: 'drafts', component: DraftsPage },
  { path: 'profile', component: ProfilePage },
  { path: 'mails/:id', component: MailDetailPage }
];
