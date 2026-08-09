import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CrearDetalleComprobante } from './crear-detalle-comprobante';

describe('CrearDetalleComprobante', () => {
  let component: CrearDetalleComprobante;
  let fixture: ComponentFixture<CrearDetalleComprobante>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CrearDetalleComprobante],
    }).compileComponents();

    fixture = TestBed.createComponent(CrearDetalleComprobante);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
