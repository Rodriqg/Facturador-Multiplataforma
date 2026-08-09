import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CrearComprobante } from './crear-comprobante';

describe('CrearComprobante', () => {
  let component: CrearComprobante;
  let fixture: ComponentFixture<CrearComprobante>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CrearComprobante],
    }).compileComponents();

    fixture = TestBed.createComponent(CrearComprobante);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
