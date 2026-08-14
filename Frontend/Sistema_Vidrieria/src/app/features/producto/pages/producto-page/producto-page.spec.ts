import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ProductoPage } from './producto-page';

describe('ProductoPage', () => {
  let component: ProductoPage;
  let fixture: ComponentFixture<ProductoPage>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ProductoPage],
    }).compileComponents();

    fixture = TestBed.createComponent(ProductoPage);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
