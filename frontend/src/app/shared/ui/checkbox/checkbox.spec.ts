import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FormControl, ReactiveFormsModule } from '@angular/forms';

import { Checkbox } from './checkbox';

@Component({
	imports: [Checkbox, ReactiveFormsModule],
	template: `<mf-checkbox [formControl]="muted">Entrar con el micrófono apagado</mf-checkbox>`
})
class Host {
	readonly muted = new FormControl(true, { nonNullable: true });
}

describe('Checkbox', () => {
	async function render() {
		const fixture = TestBed.createComponent(Host);
		await fixture.whenStable();
		const element: HTMLElement = fixture.nativeElement;
		return { fixture, host: fixture.componentInstance, element, input: element.querySelector('input')! };
	}

	it('uses the projected content as the label of the checkbox', async () => {
		const { element, input } = await render();

		expect(input.closest('label')?.textContent?.trim()).toBe('Entrar con el micrófono apagado');
		expect(element.querySelector('label')).toBe(input.closest('label'));
	});

	it('reflects the form value and reports changes', async () => {
		const { host, input } = await render();
		expect(input.checked).toBe(true);

		input.click();

		expect(host.muted.value).toBe(false);
	});

	it('follows value changes coming from the form', async () => {
		const { fixture, host, input } = await render();

		host.muted.setValue(false);
		await fixture.whenStable();

		expect(input.checked).toBe(false);
	});

	it('marks the control as touched on blur', async () => {
		const { host, input } = await render();

		input.dispatchEvent(new Event('blur'));

		expect(host.muted.touched).toBe(true);
	});

	it('does not change while the control is disabled', async () => {
		const { fixture, host, input } = await render();

		host.muted.disable();
		await fixture.whenStable();
		input.click();

		expect(input.disabled).toBe(true);
		expect(host.muted.value).toBe(true);
	});
});
