import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SelectorProducto } from './selector-producto';

describe('SelectorProducto', () => {
  let component: SelectorProducto;
  let fixture: ComponentFixture<SelectorProducto>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SelectorProducto],
    }).compileComponents();

    fixture = TestBed.createComponent(SelectorProducto);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
