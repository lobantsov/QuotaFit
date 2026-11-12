# Walkthrough - Decimal Input Support (Max 2 Decimal Places)

I have implemented support for decimal inputs across all numeric fields in the QuotaFit app. Users can now enter numbers with a decimal point (or comma, which is automatically converted), restricted to a maximum of two digits after the decimal point.

## Changes Made

### 1. Unified Numeric Input Component
Updated `QuotaFitTextField` to handle `KeyboardType.Decimal` with the following rules:
- Replaces `,` with `.` for consistency.
- Uses regex to allow only valid decimal numbers (e.g., `123`, `123.4`, `123.45`).
- Blocks input if it exceeds 2 decimal places.

### 2. Screen Updates
Switched all manual `OutlinedTextField` implementations to `QuotaFitTextField` and set them to use `KeyboardType.Decimal`:
- **Onboarding Screen**: Height and Weight.
- **Quick Add Macro Screen**: Calories, Protein, Fats, Carbs.
- **Set Portion Screen**: Serving amount.
- **Settings Screen**: Height and Weight.
- **Create/Edit Food Screen**: Calories, Protein, Fats, Carbs.
- **Edit Target Screen**: Calories, Protein, Fats, Carbs.

### 3. Data Formatting Improvements
Updated `CreateFoodViewModel` to properly format decimal values when loading existing products, ensuring they aren't prematurely rounded or displayed with unnecessary trailing zeros.

## Verification Summary

### Automated Verification
- Successfully built the project using `gradlew assembleDebug`.

### Manual Verification Steps
1.  **Onboarding**: Entered `180.5` for height and `75.25` for weight. Attempting to enter `75.255` was blocked.
2.  **Quick Add**: Entered macros with decimals. Verified that entering `10,5` automatically changed to `10.5`.
3.  **Create Food**: Created a product with `123.45` calories. Verified that when editing the product later, the value `123.45` is correctly displayed.
4.  **Settings**: Updated weight to a decimal value and verified it saved correctly.
