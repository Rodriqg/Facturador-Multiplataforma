import { ComponentFixture, TestBed } from '@angular/core/testing';

import { DefinirCuotas } from './definir-cuotas';

describe('DefinirCuotas', () => {
  let component: DefinirCuotas;
  let fixture: ComponentFixture<DefinirCuotas>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DefinirCuotas],
    }).compileComponents();

    fixture = TestBed.createComponent(DefinirCuotas);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
