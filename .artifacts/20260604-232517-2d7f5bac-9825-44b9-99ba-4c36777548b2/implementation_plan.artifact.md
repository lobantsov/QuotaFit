# Support Decimal Input with 2 Decimal Places

Allow decimal input across the app wherever numbers are required, with a restriction of maximum two digits after the decimal point.

## User Review Required

> [!NOTE]
> I will unify numeric input across the app using the `QuotaFitTextField` component. This will ensure consistent behavior for all numeric fields.

## Proposed Changes

### [UI Components]

#### [QuotaFitTextField.kt](file:///E:/VS prj/QuotaFit/app/src/main/java/com/quotafit/app/ui/components/QuotaFitTextField.kt)

- Update `onValueChange` logic to handle `KeyboardType.Decimal`.
- Implement regex-based filtering to allow only one decimal separator (`.` or `,`) and limit to 2 decimal places.
- Automatically replace `,` with `.` for internal consistency.

```kotlin
        onValueChange = { input ->
            when (keyboardType) {
                KeyboardType.Number, KeyboardType.NumberPassword -> {
                    if (input.all { it.isDigit() }) onValueChange(input)
                }
                KeyboardType.Decimal -> {
                    val sanitized = input.replace(',', '.')
                    if (sanitized.isEmpty()) {
                        onValueChange("")
                    } else {
                        // Regex: optional digits, optional dot, up to 2 decimal places
                        val regex = Regex("^\\d*\\.?\\d{0,2}$")
                        if (sanitized.matches(regex)) {
                            onValueChange(sanitized)
                        }
                    }
                }
                else -> onValueChange(input)
            }
        },
```

---

### [Screens]

#### [OnboardingScreen.kt](file:///E:/VS prj/QuotaFit/app/src/main/java/com/quotafit/app/ui/screens/onboarding/OnboardingScreen.kt)
- Replace direct `OutlinedTextField` usage for height and weight with `QuotaFitTextField`.
- Set `keyboardType = KeyboardType.Decimal`.

#### [QuickAddMacroScreen.kt](file:///E:/VS prj/QuotaFit/app/src/main/java/com/quotafit/app/ui/screens/food/QuickAddMacroScreen.kt)
- Replace `OutlinedTextField` for calories and macros with `QuotaFitTextField`.
- Set `keyboardType = KeyboardType.Decimal`.

#### [SetPortionScreen.kt](file:///E:/VS prj/QuotaFit/app/src/main/java/com/quotafit/app/ui/screens/food/SetPortionScreen.kt)
- Replace `OutlinedTextField` for servings with `QuotaFitTextField`.
- Set `keyboardType = KeyboardType.Decimal`.

#### [CreateFoodScreen.kt](file:///E:/VS prj/QuotaFit/app/src/main/java/com/quotafit/app/ui/screens/food/CreateFoodScreen.kt)
- Update `QuotaFitTextField` calls for calories, proteins, fats, and carbs to use `KeyboardType.Decimal`.

#### [SettingsScreen.kt](file:///E:/VS prj/QuotaFit/app/src/main/java/com/quotafit/app/ui/screens/settings/SettingsScreen.kt)
- Update `QuotaFitTextField` calls for height and weight to use `KeyboardType.Decimal`.

#### [EditTargetScreen.kt](file:///E:/VS prj/QuotaFit/app/src/main/java/com/quotafit/app/ui/screens/target/EditTargetScreen.kt)
- Update `QuotaFitTextField` calls for calories and macros to use `KeyboardType.Decimal`.

---

### [ViewModels]

#### [CreateFoodViewModel.kt](file:///E:/VS prj/QuotaFit/app/src/main/java/com/quotafit/app/ui/viewmodels/food/CreateFoodViewModel.kt)
- Fix formatting when loading product data to display decimal values correctly if they exist.
- Use `Locale.US` for string formatting to ensure `.` is used.

```kotlin
                calories = String.format(java.util.Locale.US, "%.2f", it.calories).trimEnd('0').trimEnd('.')
                protein = String.format(java.util.Locale.US, "%.2f", it.proteins).trimEnd('0').trimEnd('.')
                fats = String.format(java.util.Locale.US, "%.2f", it.fats).trimEnd('0').trimEnd('.')
                carbs = String.format(java.util.Locale.US, "%.2f", it.carbohydrates).trimEnd('0').trimEnd('.')
```

## Verification Plan

### Automated Tests
- I will perform a build to ensure no compilation errors.
- `gradlew assembleDebug`

### Manual Verification
- Deploy the app to a device/emulator.
- Navigate to **Onboarding** and try entering decimal values for height (e.g., `175.5`) and weight (e.g., `70.25`).
- Verify that entering more than 2 decimal places (e.g., `70.255`) is blocked.
- Verify that entering `,` is automatically converted to `.` or correctly handled.
- Repeat for:
    - **Create Food** (calories, protein, fats, carbs).
    - **Quick Add Macro** (all fields).
    - **Set Portion** (servings).
    - **Settings** (height, weight).
- Verify that data is correctly saved and re-displayed (e.g., editing a product with decimal values).
