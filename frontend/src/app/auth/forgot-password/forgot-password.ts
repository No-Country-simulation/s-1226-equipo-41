import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { LucideKeyRound, LucideMail, LucideVideo } from '@lucide/angular';

@Component({
	selector: 'mf-forgot-password',
	imports: [FormsModule, RouterLink, LucideVideo, LucideKeyRound, LucideMail],
	templateUrl: './forgot-password.html',
	styleUrl: './forgot-password.css'
})
export class ForgotPassword {
	email = signal('');
	emailSent = signal(false);

	submitResetRequest(): void {
		if (!this.email().trim()) return;
		this.emailSent.set(true);
		// TODO: Connect with password reset service
	}

	resendEmail(): void {
		if (!this.email().trim()) return;
		// TODO: Resend password reset email
	}
}
