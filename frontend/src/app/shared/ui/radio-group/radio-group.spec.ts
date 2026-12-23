import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FormControl, ReactiveFormsModule } from '@angular/forms';

import { RadioGroup, type RadioOption } from './radio-group';

@Component({
	imports: [RadioGroup, ReactiveFormsModule],
	template: `
		<mf-radio-group label="Cuándo empieza" [options]="options" [formControl]="start" />
		<mf-radio-group label="Otro grupo" [options]="options" />
	`
})
class Host {
	readonly options: RadioOption[] = [
		{ value: 'now', label: 'Empezar ahora' },
		{ value: 'scheduled', label: 'Programar' }
	];
	readonly start = new FormControl('now');
}

describe('RadioGroup', () => {
	async function render() {
		const fixture = TestBed.createComponent(Host);
		await fixture.whenStable();
		const [group, otherGroup] = fixture.nativeElement.querySelectorAll('mf-radio-group') as NodeListOf<HTMLElement>;
		const radios = [...group.querySelectorAll<HTMLInputElement>('input[type="radio"]')];
		return { fixture, host: fixture.componentInstance, group, otherGroup, radios };
	}

	it('renders one labelled radio per option inside a named radiogroup', async () => {
		const { group } = await render();

		expect(group.querySelector('[role="radiogroup"]')?.getAttribute('aria-label')).toBe('Cuándo empieza');
		expect([...group.querySelectorAll('label')].map(l => l.textContent?.trim())).toEqual([
			'Empezar ahora',
			'Programar'
		]);
	});

	it('checks the radio of the form value', async () => {
		const { radios } = await render();

		expect(radios.map(r => r.checked)).toEqual([true, false]);
	});

	it('updates the form control when the user picks another option', async () => {
		const { host, radios } = await render();

		radios[1].click();

		expect(host.start.value).toBe('scheduled');
	});

	it('follows value changes coming from the form', async () => {
		const { fixture, host, radios } = await render();

		host.start.setValue('scheduled');
		await fixture.whenStable();

		expect(radios.map(r => r.checked)).toEqual([false, true]);
	});

	it('does not share the radio name with another group', async () => {
		const { radios, otherGroup } = await render();

		expect(otherGroup.querySelector('input')!.name).not.toBe(radios[0].name);
	});

	it('disables every radio when the control is disabled', async () => {
		const { fixture, host, radios } = await render();

		host.start.disable();
		await fixture.whenStable();

		expect(radios.every(r => r.disabled)).toBe(true);
	});
});
