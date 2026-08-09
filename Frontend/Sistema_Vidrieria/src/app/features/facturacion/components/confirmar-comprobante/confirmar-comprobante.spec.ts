import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ConfirmarComprobante } from './confirmar-comprobante';

describe('ConfirmarComprobante', () => {
  let component: ConfirmarComprobante;
  let fixture: ComponentFixture<ConfirmarComprobante>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ConfirmarComprobante],
    }).compileComponents();

    fixture = TestBed.createComponent(ConfirmarComprobante);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
