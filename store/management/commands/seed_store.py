from django.core.management.base import BaseCommand
from django.utils.text import slugify

from category.models import Category
from store.models import Product, Variation


class Command(BaseCommand):
    help = "Seed categories, products, and variations for Dresses and Mobile Phones."

    def handle(self, *args, **options):
        # ---- 1. Ensure categories exist ----
        dresses_cat, _ = Category.objects.get_or_create(
            slug="dresses",
            defaults={
                "category_name": "Dresses",
                "description": "Dress category products",
            },
        )

        mobiles_cat, _ = Category.objects.get_or_create(
            slug="mobile-phones",
            defaults={
                "category_name": "Mobile Phones",
                "description": "Mobile phone category products",
            },
        )

        self.stdout.write(self.style.SUCCESS("Categories ensured: Dresses, Mobile Phones"))

        # ---- 2. Create Dress products (10) ----
        dress_sizes = ["S", "M", "L", "XL", "XXL"]
        dress_colors = ["black", "white", "blue", "green"]

        for i in range(1, 11):
            name = f"Dress Product {i}"
            slug = slugify(name)

            product, created = Product.objects.get_or_create(
                slug=slug,
                defaults={
                    "product_name": name,
                    "description": "Auto generated dress product",
                    "price": 999,
                    "images": "photos/products/default.jpg",  # you can replace later
                    "stock": 50,
                    "is_available": True,
                    "category": dresses_cat,
                },
            )

            if created:
                self.stdout.write(self.style.SUCCESS(f"Created dress product: {product.product_name}"))
            else:
                self.stdout.write(f"Dress product already exists: {product.product_name}")

            # Variations for this dress product
            # Sizes
            for size in dress_sizes:
                Variation.objects.get_or_create(
                    product=product,
                    variation_category="size",
                    variation_value=size,
                    defaults={"is_active": True},
                )

            # Colors
            for color in dress_colors:
                Variation.objects.get_or_create(
                    product=product,
                    variation_category="color",
                    variation_value=color,
                    defaults={"is_active": True},
                )

        # ---- 3. Create Mobile products (8) ----
        storages = ["128GB", "256GB", "512GB"]

        for i in range(1, 9):
            name = f"Mobile Product {i}"
            slug = slugify(name)

            product, created = Product.objects.get_or_create(
                slug=slug,
                defaults={
                    "product_name": name,
                    "description": "Auto generated mobile phone",
                    "price": 19999,
                    "images": "photos/products/default.jpg",  # replace later
                    "stock": 100,
                    "is_available": True,
                    "category": mobiles_cat,
                },
            )

            if created:
                self.stdout.write(self.style.SUCCESS(f"Created mobile product: {product.product_name}"))
            else:
                self.stdout.write(f"Mobile product already exists: {product.product_name}")

            # Storage variations (stored under "size" category)
            for storage in storages:
                Variation.objects.get_or_create(
                    product=product,
                    variation_category="size",
                    variation_value=storage,
                    defaults={"is_active": True},
                )

        self.stdout.write(self.style.SUCCESS("Seeding complete: categories, products, variations created."))
