import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { Location } from '@angular/common';
import { of, throwError } from 'rxjs';
import { ContactComponent } from './contact.component';
import { ContactService } from './contact.service';

function makeServiceSpy() {
    return jasmine.createSpyObj<ContactService>('ContactService', ['submit']);
}

async function buildFixture(service: any, context: string | null = null): Promise<ComponentFixture<ContactComponent>> {
    TestBed.resetTestingModule();
    await TestBed.configureTestingModule({
        imports: [ContactComponent],
        providers: [
            { provide: ContactService, useValue: service },
            { provide: Location, useValue: { back: jasmine.createSpy('back') } },
            {
                provide: ActivatedRoute,
                useValue: { snapshot: { queryParamMap: convertToParamMap(context ? { context } : {}) } }
            },
        ]
    }).compileComponents();
    const f = TestBed.createComponent(ContactComponent);
    f.detectChanges();
    return f;
}

function fillValidForm(component: ContactComponent) {
    component.form.setValue({
        name: 'Jane Doe',
        country: 'Switzerland',
        email: 'jane@example.com',
        query: 'Hello, I have a question.'
    });
}

describe('ContactComponent', () => {
    let service: jasmine.SpyObj<ContactService>;

    beforeEach(() => {
        service = makeServiceSpy();
    });

    it('should create', async () => {
        const fixture = await buildFixture(service);
        expect(fixture.componentInstance).toBeTruthy();
    });

    it('should render the form fields', async () => {
        const fixture = await buildFixture(service);
        const el = fixture.nativeElement as HTMLElement;
        expect(el.querySelector('#contact-name')).toBeTruthy();
        expect(el.querySelector('#contact-country')).toBeTruthy();
        expect(el.querySelector('#contact-email')).toBeTruthy();
        expect(el.querySelector('#contact-query')).toBeTruthy();
    });

    it('should mark all fields as touched and not submit when the form is invalid', async () => {
        const fixture = await buildFixture(service);
        const component = fixture.componentInstance;

        component.onSubmit();

        expect(component.form.touched).toBeTrue();
        expect(service.submit).not.toHaveBeenCalled();
    });

    it('should report a field invalid only when it is invalid and touched', async () => {
        const fixture = await buildFixture(service);
        const component = fixture.componentInstance;

        expect(component.isInvalid('name')).toBeFalse();

        component.form.get('name')!.markAsTouched();
        expect(component.isInvalid('name')).toBeTrue();

        component.form.get('name')!.setValue('Jane');
        expect(component.isInvalid('name')).toBeFalse();
    });

    it('should reject an invalid email address', async () => {
        const fixture = await buildFixture(service);
        const component = fixture.componentInstance;

        component.form.get('email')!.setValue('not-an-email');
        component.form.get('email')!.markAsTouched();

        expect(component.isInvalid('email')).toBeTrue();
    });

    it('should submit a valid form and show the success message', async () => {
        service.submit.and.returnValue(of({ id: 'some-uuid' }));
        const fixture = await buildFixture(service);
        const component = fixture.componentInstance;
        fillValidForm(component);

        component.onSubmit();
        fixture.detectChanges();

        expect(service.submit).toHaveBeenCalledTimes(1);
        const submitted = service.submit.calls.mostRecent().args[0];
        expect(submitted.name).toBe('Jane Doe');
        expect(submitted.email).toBe('jane@example.com');
        expect(component.submitted()).toBeTrue();
        expect(component.submitting()).toBeFalse();

        const el = fixture.nativeElement as HTMLElement;
        expect(el.querySelector('[data-testid="contact-success"]')).toBeTruthy();
        expect(el.querySelector('form')).toBeNull();
    });

    it('should forward the context query param', async () => {
        service.submit.and.returnValue(of({ id: 'some-uuid' }));
        const fixture = await buildFixture(service, 'pricing');
        const component = fixture.componentInstance;
        fillValidForm(component);

        component.onSubmit();

        expect(service.submit.calls.mostRecent().args[0].context).toBe('pricing');
    });

    it('should submit without context when no query param is present', async () => {
        service.submit.and.returnValue(of({ id: 'some-uuid' }));
        const fixture = await buildFixture(service);
        const component = fixture.componentInstance;
        fillValidForm(component);

        component.onSubmit();

        expect(service.submit.calls.mostRecent().args[0].context).toBeUndefined();
    });

    it('should show a generic error when the submission fails', async () => {
        service.submit.and.returnValue(throwError(() => new Error('429')));
        const fixture = await buildFixture(service);
        const component = fixture.componentInstance;
        fillValidForm(component);

        component.onSubmit();
        fixture.detectChanges();

        expect(component.submitted()).toBeFalse();
        expect(component.submitting()).toBeFalse();
        expect(component.error()).toBeTruthy();

        const el = fixture.nativeElement as HTMLElement;
        expect(el.querySelector('[data-testid="contact-error"]')).toBeTruthy();
    });

    it('should navigate back when the back button is used', async () => {
        const fixture = await buildFixture(service);
        const location = TestBed.inject(Location);

        fixture.componentInstance.goBack();

        expect(location.back).toHaveBeenCalled();
    });
});
