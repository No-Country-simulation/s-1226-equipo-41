import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { LucideEye, LucideEyeOff, LucideVideo } from '@lucide/angular';

@Component({
	selector: 'mf-login',
	imports: [FormsModule, RouterLink, LucideVideo, LucideEye, LucideEyeOff],
	templateUrl: './login.html',
	styleUrl: './login.css'
})
export class Login {
	meetingCode = signal('');
	email = signal('');
	password = signal('');
	showPassword = signal(false);

	togglePasswordVisibility(): void {
		this.showPassword.update(visible => !visible);
	}

	joinMeeting(): void {
		const code = this.meetingCode().trim();
		if (!code) return;
		// TODO: Connect with lobby navigation
	}

	submitLogin(): void {
		if (!this.email().trim() || !this.password()) return;
		// TODO: Connect with auth service
	}
}
