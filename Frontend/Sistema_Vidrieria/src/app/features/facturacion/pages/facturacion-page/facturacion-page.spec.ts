import { ComponentFixture, TestBed } from '@angular/core/testing';

import { FacturacionPage } from './facturacion-page';

describe('FacturacionPage', () => {
  let component: FacturacionPage;
  let fixture: ComponentFixture<FacturacionPage>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FacturacionPage],
    }).compileComponents();

    fixture = TestBed.createComponent(FacturacionPage);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
