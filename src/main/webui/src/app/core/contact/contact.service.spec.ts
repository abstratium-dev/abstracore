import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { ContactRequest, ContactResponse, ContactService } from './contact.service';

describe('ContactService', () => {
    let service: ContactService;
    let httpMock: HttpTestingController;

    beforeEach(() => {
        TestBed.configureTestingModule({
            providers: [
                provideHttpClient(),
                provideHttpClientTesting()
            ]
        });
        service = TestBed.inject(ContactService);
        httpMock = TestBed.inject(HttpTestingController);
    });

    afterEach(() => {
        httpMock.verify();
    });

    it('should be created', () => {
        expect(service).toBeTruthy();
    });

    it('should POST the request to /public/contact', () => {
        const request: ContactRequest = {
            name: 'Jane Doe',
            country: 'Switzerland',
            email: 'jane@example.com',
            query: 'Hello, I have a question.',
            context: 'pricing'
        };

        let response: ContactResponse | undefined;
        service.submit(request).subscribe(r => response = r);

        const req = httpMock.expectOne('/public/contact');
        expect(req.request.method).toBe('POST');
        expect(req.request.body).toEqual(request);
        req.flush({ id: 'some-uuid' });

        expect(response).toEqual({ id: 'some-uuid' });
    });

    it('should propagate errors', () => {
        const request: ContactRequest = {
            name: 'Jane Doe',
            country: 'Switzerland',
            email: 'jane@example.com',
            query: 'Hello'
        };

        let error: any;
        service.submit(request).subscribe({ error: e => error = e });

        const req = httpMock.expectOne('/public/contact');
        req.error(new ProgressEvent('error'), { status: 429, statusText: 'Too Many Requests' });

        expect(error).toBeTruthy();
        expect(error.status).toBe(429);
    });
});
