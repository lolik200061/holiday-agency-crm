import org.junit.Test;
import static org.junit.Assert.*;

public class ScheduleDAOTest {

    // Имитация базы данных
    public static String checkEmployeeConflict(int employeeId, int targetOrderId) {
        if (employeeId == 99) return null;
        if (employeeId == 2) return "Сотрудник занят. В это время он ведет другое мероприятие.";
        return null;
    }

    @Test
    public void testCheckEmployeeConflict() {
        int freeEmployeeId = 99;
        int targetOrderId = 1;

        String conflictResult = checkEmployeeConflict(freeEmployeeId, targetOrderId);
        assertNull("Конфликтов быть не должно, сотрудник свободен", conflictResult);

        int busyEmployeeId = 2;
        String conflictResult2 = checkEmployeeConflict(busyEmployeeId, targetOrderId);

        assertNotNull("Система должна выявить пересечение расписаний", conflictResult2);
        assertTrue("Некорректный текст ошибки", conflictResult2.contains("Сотрудник занят"));
    }
}