import { Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { MailFormComponent } from './components/mail-form/mail-form';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, MailFormComponent],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  protected readonly title = signal('client');
}
