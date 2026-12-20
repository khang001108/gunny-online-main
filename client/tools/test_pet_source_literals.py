"""Guard source defaults against unrelated switch-case assignments."""
import unittest
from source_pet_effects import literals
from pet_source_literals import constructor


class SourceDefaults(unittest.TestCase):
    def test_bool_is_false_unless_selected_case_sets_it(self):
        text = '''private bool m_percent;
public Heal(string elementID) {
switch(elementID) {
case "1":
m_value = 800;
break;
case "2":
m_percent = true;
m_value = 2;
break;
}
}'''
        self.assertEqual(literals(text, 1), {'m_percent': False, 'm_value': 800.0})
        self.assertEqual(literals(text, 2), {'m_percent': True, 'm_value': 2.0})

    def test_constructor_applies_only_matching_condition(self):
        text = '''public Heal(string elementID) {
if (elementID == "2") { m_percent = true; }
else { m_value = 800; }
}'''
        self.assertEqual(constructor(text, 'Heal', 1, {'m_percent': False}),
                         {'m_percent': False, 'm_value': 800.0})
        self.assertEqual(constructor(text, 'Heal', 2, {'m_percent': False}),
                         {'m_percent': True})


if __name__ == '__main__':
    unittest.main()
