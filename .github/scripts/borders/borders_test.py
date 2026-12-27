# Run: python3 .github/scripts/borders/borders_test.py
import unittest
from borders import label, tidy
class T(unittest.TestCase):
    def test_names(self): self.assertEqual([tidy("Cymru / Wales", "Wales", "GB")[0], tidy("Woj Małopolskie", "Lesser Poland Voivodeship", "PL")[0], tidy("Sardigna/Sardegna", "Sardinia", "IT")[0], tidy("Bayern", "Bavaria", "DE"), tidy("Республика Саха (Якутия)", "Sakha Republic", "RU")[0], tidy("Trentino-Alto Adige", "", "IT")[0], tidy("Casablanca-Settat ⵜⴰⴷ الدار", "Casablanca-Settat", "MA")[0], tidy("Laâyoune", "x", "MA")[0]],
        ["Wales", "Małopolskie", "Sardinia", ("Bayern", "Bavaria"), "Республика Саха", "Trentino-Alto Adige", "Casablanca-Settat", "Laâyoune"])
    def test_label(self): self.assertEqual([label("US", "US-TX", "Texas", "Texas"), label("XK", None, "Prizren", ""), label("SI", None, "", "")], ["US-TX|Texas|Texas", "XK-Prizren|Prizren|", "SI||"])
if __name__ == "__main__": unittest.main()
