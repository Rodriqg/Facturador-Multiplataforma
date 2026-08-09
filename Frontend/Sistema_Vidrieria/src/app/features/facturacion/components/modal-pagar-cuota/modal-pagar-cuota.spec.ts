import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ModalPagarCuota } from './modal-pagar-cuota';

describe('ModalPagarCuota', () => {
  let component: ModalPagarCuota;
  let fixture: ComponentFixture<ModalPagarCuota>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ModalPagarCuota],
    }).compileComponents();

    fixture = TestBed.createComponent(ModalPagarCuota);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
