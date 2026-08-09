import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SelectorCliente } from './selector-cliente';

describe('SelectorCliente', () => {
  let component: SelectorCliente;
  let fixture: ComponentFixture<SelectorCliente>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SelectorCliente],
    }).compileComponents();

    fixture = TestBed.createComponent(SelectorCliente);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
