import { Component, forwardRef, input, signal } from '@angular/core';
import { type ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

let nextId = 0;

@Component({
	selector: 'mf-input-field',
	providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => InputField), multi: true }],
	host: { class: 'flex flex-col gap-1.5' },
	template: `
		<label class="font-medium" [for]="inputId">{{ label() }}</label>
		<input
			class="w-full rounded-md border bg-background px-3 py-1.25 placeholder:text-muted-foreground focus-visible:ring-2 focus-visible:outline-none disabled:cursor-not-allowed disabled:opacity-50"
			[class]="
				error()
					? 'border-destructive focus-visible:ring-destructive/30'
					: 'border-input focus-visible:border-primary focus-visible:ring-ring'
			"
			[id]="inputId"
			[type]="type()"
			[placeholder]="placeholder()"
			[attr.autocomplete]="autocomplete()"
			[attr.aria-invalid]="error() ? true : null"
			[attr.aria-describedby]="message() ? messageId : null"
			[value]="value()"
			[disabled]="disabled()"
			(input)="onInput($event)"
			(blur)="onTouched()"
		/>
		@if (message()) {
			<p class="text-xs" [class]="error() ? 'text-destructive-foreground' : 'text-muted-foreground'" [id]="messageId">
				{{ message() }}
			</p>
		}
	`
})
export class InputField implements ControlValueAccessor {
	readonly label = input.required<string>();
	readonly type = input<'text' | 'email' | 'password' | 'date' | 'time'>('text');
	readonly placeholder = input('');
	readonly autocomplete = input<string>();
	readonly hint = input<string>();
	/** Shown instead of the hint and marks the input as invalid. */
	readonly error = input<string>();

	protected readonly inputId = `mf-input-${nextId++}`;
	protected readonly messageId = `${this.inputId}-message`;
	protected readonly value = signal('');
	protected readonly disabled = signal(false);

	protected message() {
		return this.error() || this.hint();
	}

	private onChange: (value: string) => void = () => undefined;
	protected onTouched: () => void = () => undefined;

	writeValue(value: string | null): void {
		this.value.set(value ?? '');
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

	protected onInput(event: Event): void {
		const value = (event.target as HTMLInputElement).value;
		this.value.set(value);
		this.onChange(value);
	}
}
