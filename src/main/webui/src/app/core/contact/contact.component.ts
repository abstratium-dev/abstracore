import { CommonModule, Location } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { ContactService } from './contact.service';

@Component({
    selector: 'app-contact',
    imports: [CommonModule, ReactiveFormsModule],
    templateUrl: './contact.component.html',
    styleUrl: './contact.component.scss',
})
export class ContactComponent {
    private contactService = inject(ContactService);
    private location = inject(Location);
    private route = inject(ActivatedRoute);
    private fb = inject(FormBuilder);

    submitting = signal(false);
    submitted = signal(false);
    error = signal<string | null>(null);

    form = this.fb.group({
        name: ['', [Validators.required, Validators.maxLength(255)]],
        country: ['', [Validators.required, Validators.maxLength(100)]],
        email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
        query: ['', [Validators.required, Validators.maxLength(5000)]],
    });

    isInvalid(field: string): boolean {
        const control = this.form.get(field);
        return !!control && control.invalid && control.touched;
    }

    onSubmit(): void {
        if (this.form.invalid) {
            this.form.markAllAsTouched();
            return;
        }

        this.submitting.set(true);
        this.error.set(null);

        const context = this.route.snapshot.queryParamMap.get('context') ?? undefined;
        const value = this.form.getRawValue();

        this.contactService.submit({
            name: value.name ?? '',
            country: value.country ?? '',
            email: value.email ?? '',
            query: value.query ?? '',
            context,
        }).subscribe({
            next: () => {
                this.submitting.set(false);
                this.submitted.set(true);
            },
            error: (err) => {
                console.error('Error submitting contact form:', err);
                this.submitting.set(false);
                this.error.set('Your message could not be sent. Please try again later.');
            }
        });
    }

    goBack(): void {
        this.location.back();
    }
}
