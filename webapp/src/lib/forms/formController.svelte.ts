export type FormStatus = 'idle' | 'dirty' | 'invalid' | 'submitting' | 'success' | 'error';

export type FormFieldErrors<T extends object> = Partial<Record<keyof T, string>>;

export interface FormControllerOptions<T extends object> {
	initialValues: T;
	validate: (values: T) => FormFieldErrors<T>;
	onSubmit: (values: T) => void | Promise<void>;
	toErrorMessage?: (cause: unknown) => string;
}

/**
 * Shared UI form lifecycle for Svelte 5.
 *
 * Keeps field validation and submission state in one place, rejects duplicate
 * submissions, and never treats a rejected async operation as success.
 * Values are shallow-copied; callers should replace nested values via setField.
 */
export function createFormController<T extends object>(options: FormControllerOptions<T>) {
	const initialValues = { ...options.initialValues };
	let values = $state<T>({ ...initialValues });
	let fieldErrors = $state<FormFieldErrors<T>>({});
	let status = $state<FormStatus>('idle');
	let formError = $state<string | null>(null);
	let dirty = $state(false);

	function validate(): boolean {
		const nextErrors = options.validate({ ...values });
		fieldErrors = nextErrors;
		const valid = Object.keys(nextErrors).length === 0;
		if (!valid) status = 'invalid';
		return valid;
	}

	function setField<K extends keyof T>(key: K, value: T[K]): void {
		if (status === 'submitting') return;
		values = { ...values, [key]: value };
		const nextErrors = { ...fieldErrors };
		delete nextErrors[key];
		fieldErrors = nextErrors;
		formError = null;
		dirty = true;
		status = 'dirty';
	}

	async function submit(): Promise<boolean> {
		if (status === 'submitting') return false;
		formError = null;
		if (!validate()) return false;

		status = 'submitting';
		try {
			await options.onSubmit({ ...values });
			status = 'success';
			dirty = false;
			return true;
		} catch (cause) {
			formError = options.toErrorMessage?.(cause)
				?? (cause instanceof Error ? cause.message : 'No se pudo completar el formulario.');
			status = 'error';
			return false;
		}
	}

	function reset(nextValues: T = initialValues): boolean {
		if (status === 'submitting') return false;
		values = { ...nextValues };
		fieldErrors = {};
		formError = null;
		dirty = false;
		status = 'idle';
		return true;
	}

	return {
		get values() { return values; },
		get fieldErrors() { return fieldErrors; },
		get status() { return status; },
		get formError() { return formError; },
		get dirty() { return dirty; },
		get submitting() { return status === 'submitting'; },
		setField,
		validate,
		submit,
		reset
	};
}
