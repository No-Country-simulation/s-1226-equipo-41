const keyCodes: Record<string, number> = {
	Tab: 9,
	Enter: 13,
	Escape: 27,
	' ': 32,
	End: 35,
	Home: 36,
	ArrowUp: 38,
	ArrowDown: 40
};

/** Dispatches a keydown with `keyCode` set: the CDK still reads it and jsdom does not derive it from `key`. */
export function pressKey(target: EventTarget, key: string): KeyboardEvent {
	const event = new KeyboardEvent('keydown', { key, bubbles: true, cancelable: true });
	Object.defineProperty(event, 'keyCode', { get: () => keyCodes[key] });
	target.dispatchEvent(event);
	return event;
}
