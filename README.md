# Input Guard

مكتبة صغيرة لتطبيقات JavaFX تؤدى وظيفتين:

1. **حارس وقت التشغيل**: يمنع كتابة الحروف فى خانات الأرقام وخانات التاريخ فى كل نوافذ التطبيق، بسطر واحد.
2. **فاحص للمشروع**: يقرأ ملفات FXML و Java ويخرج قائمة بالخانات الرقمية التى نسيت تعليمها، ويمكنه إصلاح ملفات FXML بنفسه.

تحتاج Java 17 و JavaFX 21 أو أحدث.

## التركيب

من داخل مجلد المكتبة، مرة واحدة على كل جهاز:

```powershell
mvn install
```

ثم فى `pom.xml` لكل مشروع:

```xml
<dependency>
    <groupId>com.hamzatech</groupId>
    <artifactId>input-guard</artifactId>
    <version>1.1.1</version>
</dependency>
```

وإذا كان المشروع يستخدم `module-info.java`:

```java
requires com.hamzatech.inputguard;
```

## الاستخدام

### 1. تشغيل الحارس

سطر واحد فى `Application.start()`:

```java
InputGuard.install();
```

من هذه اللحظة:

- كل `DatePicker` محمى تلقائياً، بدون أى علامة.
- كل `TextField` عليه علامة رقمية محمى.
- كل خلية جدول عمودها عليه علامة رقمية محمية.

### 2. تعليم الخانات الرقمية

العلامة هى `styleClass` على الخانة:

| العلامة | ما تقبله الخانة |
|---|---|
| `integer` أو `numeric` | أرقام صحيحة فقط |
| `decimal` | أرقام بفاصلة عشرية |
| `decimal-2` | فاصلة عشرية بخانتين كحد أقصى (أى رقم بدل 2) |
| `signed` | تضاف مع ما سبق للسماح بإشارة السالب |
| `max-digits-6` | تضاف مع ما سبق: ستة أرقام كحد أقصى قبل الفاصلة العشرية (أى رقم من 1 إلى 99 بدل 6). بدونها الحد 18 رقماً |
| `free-text` | استثناء: الخانة تقبل أى نص والفاحص يتوقف عن السؤال عنها |

فى FXML (الفاصل بين أكثر من علامة هو الفاصلة):

```xml
<TextField fx:id="qtyField" styleClass="integer"/>
<TextField fx:id="priceField" styleClass="amount-box, decimal-2"/>
<TextField fx:id="offsetField" styleClass="decimal-2, signed"/>
<TextField fx:id="yearField" styleClass="integer, max-digits-4"/>
```

وفى الكود:

```java
InputGuard.integer(qtyField);
InputGuard.decimal(priceField, 2);
InputGuard.signed(InputGuard.decimal(offsetField, 2));
InputGuard.maxDigits(InputGuard.integer(yearField), 4);
InputGuard.freeText(vatNumberField);
```

إذا كانت خاناتك تُبنى عبر دالة واحدة، فعلّم داخلها مرة واحدة والفاحص يفهم أن كل خانة خرجت منها معلَّمة:

```java
private static TextField numberField() {
    TextField field = new TextField();
    InputGuard.decimal(field, 2);
    return field;
}
```

### 3. خلايا الجداول

```java
qtyColumn.setCellFactory(GuardedCells.integer());           // عمود Integer
priceColumn.setCellFactory(GuardedCells.decimal(2));        // عمود BigDecimal
weightColumn.setCellFactory(GuardedCells.decimalAsDouble(3)); // عمود Double
```

أو أبقِ الـ cell factory الحالى وضع العلامة على العمود نفسه: `<TableColumn styleClass="decimal-2"/>`.

`GuardedCells.integer()` لا يقبل أكثر من 9 أرقام، حتى تتسع القيمة دائماً فى `Integer`. وإذا وضعت العلامة على عمود قيمه `Integer`، أضف معها `max-digits-9`.

### 4. قراءة القيم

```java
BigDecimal price = Inputs.decimal(priceField);        // الخانة الفارغة = صفر
BigDecimal discount = Inputs.decimalOrNull(discountField); // الخانة الفارغة = null
int qty = Inputs.integer(qtyField);
LocalDate date = Inputs.date(datePicker);             // يشمل تاريخاً كُتب ولم يُضغط بعده Enter
```

الخانة الفارغة لا ترمى خطأ أبداً. النص الذى ليس رقماً أصلاً (مثل `12abc`) يرمى `IllegalArgumentException` فيه اسم الخانة، لأن تحويله إلى صفر بصمت يخفى خطأ حقيقياً.

## ماذا يفعل الحارس بالضبط

- يرفض الحرف غير المسموح لحظة كتابته، ويغطى اللصق أيضاً.
- يحوّل الأرقام العربية `٠-٩` إلى `0-9`، والفاصلة `,` و `٫` إلى `.` فى الخانات العشرية.
- عند لصق `1,250.50` يصبح `1250.50`. ولصق نص فيه حروف يُرفض كله.
- لا يقبل قبل الفاصلة العشرية أكثر من 18 رقماً، أو العدد الذى تحدده `max-digits-N`، فلا يكتب المستخدم رقماً لا يتسع له `long`. الرقم الزائد يُرفض بالوميض كأى حرف مرفوض، وكذلك حذف الفاصلة العشرية إذا كان سيجمع أرقاماً أكثر من الحد.
- عند مغادرة الخانة يكمل الرقم الناقص: `12.` تصبح `12` و `.5` تصبح `0.5`.
- عند مغادرة خانة تاريخ فيها تاريخ مستحيل مثل `99/99/9999` تومض الخانة بالأحمر، لأن JavaFX يتجاهل النص بصمت.
- يومض وميضاً قصيراً عند رفض حرف، حتى لا يظن المستخدم أن لوحة المفاتيح معطلة.

وما **لا** يفعله، عن قصد:

- لا يفحص النص الذى يضعه البرنامج نفسه بـ `setText`، حتى لو كان المؤشر داخل الخانة لحظتها (مثل شاشة تحمّل سجلاً والمستخدم واقف فى إحدى خاناتها). المقيَّد هو ما يكتبه المستخدم أو يلصقه فقط.
- لا يلمس خانة لها `TextFormatter` خاص بها.
- لا يقيّد `DatePicker` صيغته فيها أسماء شهور مثل `15 Mar 2026`.
- لا يسمح بإشارة السالب إلا مع `signed`.

للتحكم فى السلوك:

```java
InputGuard.install(new GuardConfig()
        .feedback(false)      // بدون الوميض الأحمر
        .guardDates(false)    // لا تلمس خانات التاريخ
        .devWarnings(true));  // تحذير فى الـ log عن خانة اسمها يوحى برقم وليست معلَّمة
```

تحذيرات التطوير تعمل أيضاً بتشغيل التطبيق مع `-Dinputguard.dev=true`.

## الفاحص

### من سطر الأوامر

```powershell
java -jar target\input-guard-1.1.1.jar J:\java\git\my-project
```

يحتاج Java 17 أو أحدث. الخيارات:

| الخيار | وظيفته |
|---|---|
| `--fix` | يضيف `styleClass` الناقص لخانات FXML التى يقرؤها الكود كأرقام |
| `--strict` | يعتبر الخانات المشتبه بها بالاسم فقط فشلاً أيضاً |
| `--no-install-check` | لا يشترط وجود `InputGuard.install()` |

رمز الخروج `0` إذا كان المشروع نظيفاً و `1` إذا وُجد شىء.

بعد `--fix` راجع التعديل بـ `git diff` قبل الـ commit. التعديل يمس خاصية `styleClass` فقط ولا يغيّر أى شىء آخر فى الملف.

### كاختبار يُفشل البناء

أضف هذا الاختبار لكل مشروع، وبعدها لن تمر خانة رقمية جديدة بلا علامة:

```java
class InputGuardCheckTest {
    @Test
    void numericFieldsAreGuarded() {
        ProjectScanner.scan(Path.of(".")).assertClean();
    }
}
```

فى مشروع متعدد الـ modules، إذا كان `InputGuard.install()` فى module آخر:

```java
ProjectScanner.scan(Path.of("."), new ProjectScanner.Options(false)).assertClean();
```

### كيف يعرف أن الخانة رقمية

من استخدامها فى الكود لا من اسمها:

- نصها يذهب إلى `Integer.parseInt` أو `new BigDecimal` وأمثالهما، مباشرة أو عبر متغير.
- نصها يذهب إلى دالة من دوال المشروع نفسه تنتهى بتحويل رقمى، مثل `Ui.parseNumber(...)`. الفاحص يتعرف على هذه الدوال من محتواها ويتتبع استدعاء بعضها لبعض.
- نوع الناتج يحدد العلامة المقترحة: `int` و `Integer` تعنى `integer`، و `BigDecimal` و `double` تعنى `decimal`.

الخانات التى يوحى اسمها فقط برقم (مثل `totalAmountField`) تظهر فى قائمة ثانية للمراجعة ولا تُفشل البناء إلا مع `--strict`.

### حدود الفاحص

الفاحص يقرأ النص ولا يترجم الكود، لذلك:

- قد يفوته ما يُقرأ بطريقة لا يعرفها: ربط `bindBidirectional` بمحوّل، أو قيمة تُحفظ من خلية جدول، أو محرر `ComboBox`.
- الإصلاح التلقائى لملفات FXML فقط. الخانات المبنية بالكود يذكر مكانها والسطر المطلوب وتُعدَّل باليد.
- لا يعرف هل الخانة تحتاج قيماً سالبة. أضف `signed` بنفسك حيث يلزم.
- عند إنذار خاطئ ضع `free-text` على الخانة.
