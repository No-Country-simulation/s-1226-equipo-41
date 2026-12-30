import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { LucideKeyRound, LucideVideo } from '@lucide/angular';

@Component({
	selector: 'mf-forgot-password',
	imports: [FormsModule, RouterLink, LucideVideo, LucideKeyRound],
	templateUrl: './forgot-password.html',
	styleUrl: './forgot-password.css'
})
export class ForgotPassword {
	email = signal('');

	submitResetRequest(): void {
		if (!this.email().trim()) return;
		// TODO: Connect with password reset service
	}
}
