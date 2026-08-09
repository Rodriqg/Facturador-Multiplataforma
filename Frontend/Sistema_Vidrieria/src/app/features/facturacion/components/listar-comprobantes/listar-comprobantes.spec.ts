import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ListarComprobantes } from './listar-comprobantes';

describe('ListarComprobantes', () => {
  let component: ListarComprobantes;
  let fixture: ComponentFixture<ListarComprobantes>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ListarComprobantes],
    }).compileComponents();

    fixture = TestBed.createComponent(ListarComprobantes);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
