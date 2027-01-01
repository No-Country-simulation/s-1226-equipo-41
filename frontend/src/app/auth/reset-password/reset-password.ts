import { Component, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
	LucideAlertTriangle,
	LucideCheckCircle2,
	LucideEye,
	LucideEyeOff,
	LucideKeyRound,
	LucideVideo
} from '@lucide/angular';

@Component({
	selector: 'mf-reset-password',
	imports: [
		FormsModule,
		RouterLink,
		LucideVideo,
		LucideKeyRound,
		LucideEye,
		LucideEyeOff,
		LucideCheckCircle2,
		LucideAlertTriangle
	],
	templateUrl: './reset-password.html',
	styleUrl: './reset-password.css'
})
export class ResetPassword {
	newPassword = signal('');
	confirmPassword = signal('');
	showNewPassword = signal(false);
	showConfirmPassword = signal(false);
	passwordUpdated = signal(false);
	linkExpired = signal(false);

	passwordsMatch = computed(() => this.newPassword().length >= 8 && this.newPassword() === this.confirmPassword());

	toggleNewPasswordVisibility(): void {
		this.showNewPassword.update(visible => !visible);
	}

	toggleConfirmPasswordVisibility(): void {
		this.showConfirmPassword.update(visible => !visible);
	}

	submitNewPassword(): void {
		if (!this.passwordsMatch()) return;
		this.passwordUpdated.set(true);
		// TODO: Connect with password reset confirmation service
	}
}
