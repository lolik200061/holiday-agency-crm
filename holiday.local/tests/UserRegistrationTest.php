<?php
use PHPUnit\Framework\TestCase;

class UserRegistrationTest extends TestCase
{
    // Метод, имитирующий логику из register.php
    public function normalizePhone($inputPhone) {
        $clean_phone = preg_replace('/[^0-9]/', '', $inputPhone);
        if (strlen($clean_phone) === 11 && strpos($clean_phone, '8') === 0) {
            $clean_phone = '7' . substr($clean_phone, 1);
        } elseif (strlen($clean_phone) === 10) {
            $clean_phone = '7' . $clean_phone;
        }
        return '+' . $clean_phone;
    }

    public function testPhoneNormalization()
    {
        // Проверка номера с лишними символами
        $this->assertEquals('+79991234567', $this->normalizePhone('8 (999) 123-45-67'));
        // Проверка номера, введенного с 7
        $this->assertEquals('+79991234567', $this->normalizePhone('+7 999 123 45 67'));
        // Проверка номера без кода страны (10 цифр)
        $this->assertEquals('+79991234567', $this->normalizePhone('9991234567'));
    }
}
?>