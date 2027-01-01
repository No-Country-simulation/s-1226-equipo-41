import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { LucideEye, LucideEyeOff, LucideVideo } from '@lucide/angular';

@Component({
	selector: 'mf-register',
	imports: [FormsModule, RouterLink, LucideVideo, LucideEye, LucideEyeOff],
	templateUrl: './register.html',
	styleUrl: './register.css'
})
export class Register {
	name = signal('');
	email = signal('');
	password = signal('');
	showPassword = signal(false);

	togglePasswordVisibility(): void {
		this.showPassword.update(visible => !visible);
	}

	submitRegister(): void {
		if (!this.name().trim() || !this.email().trim() || this.password().length < 8) {
			return;
		}
		// TODO: Connect with auth registration service
	}
}
