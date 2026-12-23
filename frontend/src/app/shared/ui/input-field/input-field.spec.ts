import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FormControl, ReactiveFormsModule } from '@angular/forms';

import { InputField } from './input-field';

@Component({
	imports: [InputField, ReactiveFormsModule],
	template: `<mf-input-field label="Título" hint="Lo ven los invitados." [error]="error()" [formControl]="title" />`
})
class Host {
	readonly title = new FormControl('Daily', { nonNullable: true });
	readonly error = signal<string | undefined>(undefined);
}

describe('InputField', () => {
	async function render() {
		const fixture = TestBed.createComponent(Host);
		await fixture.whenStable();
		const element: HTMLElement = fixture.nativeElement;
		return { fixture, host: fixture.componentInstance, input: element.querySelector('input')!, element };
	}

	it('labels the input', async () => {
		const { input, element } = await render();

		const label = element.querySelector('label')!;
		expect(label.htmlFor).toBe(input.id);
		expect(label.textContent).toBe('Título');
	});

	it('shows the form value and reports what the user types', async () => {
		const { host, input } = await render();
		expect(input.value).toBe('Daily');

		input.value = 'Retro';
		input.dispatchEvent(new Event('input'));

		expect(host.title.value).toBe('Retro');
	});

	it('marks the control as touched on blur', async () => {
		const { host, input } = await render();

		input.dispatchEvent(new Event('blur'));

		expect(host.title.touched).toBe(true);
	});

	it('follows the disabled state of the form control', async () => {
		const { fixture, host, input } = await render();

		host.title.disable();
		await fixture.whenStable();

		expect(input.disabled).toBe(true);
	});

	it('describes the input with the hint', async () => {
		const { input, element } = await render();

		const describedBy = input.getAttribute('aria-describedby')!;
		expect(element.querySelector(`#${describedBy}`)?.textContent?.trim()).toBe('Lo ven los invitados.');
		expect(input.hasAttribute('aria-invalid')).toBe(false);
	});

	it('replaces the hint with the error and marks the input as invalid', async () => {
		const { fixture, host, input, element } = await render();

		host.error.set('Ingresá un título.');
		await fixture.whenStable();

		const describedBy = input.getAttribute('aria-describedby')!;
		expect(element.querySelector(`#${describedBy}`)?.textContent?.trim()).toBe('Ingresá un título.');
		expect(input.getAttribute('aria-invalid')).toBe('true');
		expect(element.textContent).not.toContain('Lo ven los invitados.');
	});
});
