import { Component, forwardRef, input, signal } from '@angular/core';
import { type ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

export interface RadioOption {
	value: string;
	label: string;
}

let nextId = 0;

/** Native radios underneath: the browser already moves the selection with the arrow keys. */
@Component({
	selector: 'mf-radio-group',
	providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => RadioGroup), multi: true }],
	template: `
		<div class="flex flex-wrap gap-x-6 gap-y-2" role="radiogroup" [attr.aria-label]="label()">
			@for (option of options(); track option.value) {
				<label class="flex items-center gap-2 has-disabled:cursor-not-allowed has-disabled:opacity-50">
					<input
						class="size-4 appearance-none rounded-full border border-input bg-background checked:border-[5px] checked:border-primary focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
						type="radio"
						[name]="name"
						[value]="option.value"
						[checked]="option.value === value()"
						[disabled]="disabled()"
						(change)="select(option.value)"
						(blur)="onTouched()"
					/>
					{{ option.label }}
				</label>
			}
		</div>
	`
})
export class RadioGroup implements ControlValueAccessor {
	readonly label = input.required<string>();
	readonly options = input.required<RadioOption[]>();

	protected readonly name = `mf-radio-group-${nextId++}`;
	protected readonly value = signal<string | null>(null);
	protected readonly disabled = signal(false);

	private onChange: (value: string) => void = () => undefined;
	protected onTouched: () => void = () => undefined;

	writeValue(value: string | null): void {
		this.value.set(value);
	}

	registerOnChange(fn: (value: string) => void): void {
		this.onChange = fn;
	}

	registerOnTouched(fn: () => void): void {
		this.onTouched = fn;
	}

	setDisabledState(isDisabled: boolean): void {
		this.disabled.set(isDisabled);
	}

	protected select(value: string): void {
		this.value.set(value);
		this.onChange(value);
	}
}
