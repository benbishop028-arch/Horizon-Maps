# Run: python3 .github/scripts/cameras/cameras_test.py
import base64, struct, unittest
from cameras import cameras, facing, pack, question
node = lambda i, a, o, **t: dict(type="node", id=i, lat=a, lon=o, tags=t)
L = [node(1, 51.5, -0.1, highway="speed_camera", direction="NE"), node(2, -33.9, 151.2, highway="speed_camera"), node(3, 51.4, -0.2, enforcement="traffic_signals", direction="350.4"),
     node(4, 48.85, 2.35, man_made="surveillance"), dict(type="relation", id=9, members=[dict(type="node", ref=4, role="device"), dict(type="node", ref=2, role="from")]), node(1, 51.5, -0.1, highway="speed_camera", direction="NE")]
class T(unittest.TestCase):
    def test_cameras(self): self.assertEqual(cameras(L), [(-3390000, 15120000, -1, 0), (4885000, 235000, -1, 1), (5140000, -20000, 350, 1), (5150000, -10000, 45, 0)])
    def test_facing(self): self.assertEqual([facing({"direction": v}) for v in ("forward", "", "90;270", "360", "wsw", "nan", "inf")], [-1, -1, -1, 0, 247, -1, -1])
    # (SpeedCamsTest.kt reads this same file)
    def test_file(self):
        b = pack(cameras(L)); self.assertEqual(len(b), 9 + 4 * 11); self.assertEqual(struct.unpack(">4i", b[9:25]), (-3390000, 8275000, 255000, 10000))
        self.assertEqual(base64.b64encode(b).decode(), open(__file__.replace("cameras_test.py", "sample.txt")).read().strip())
    def test_question(self): self.assertEqual(question(3, 10).count("(-60,3,80,10)"), 3)
if __name__ == "__main__": unittest.main()
