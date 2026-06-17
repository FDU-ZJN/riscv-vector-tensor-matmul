package Unit

import chisel3._
import chisel3.tester._
import org.scalatest.FreeSpec
import chisel3.experimental.BundleLiterals._
class TestData extends Bundle {
    val data = UInt(8.W)
  }
class RingBuffTester extends FreeSpec with ChiselScalatestTester {
  "RingBuff should handle dual port input and output correctly" in {
    test(new RingBuff(() => new TestData, len = 8, rchannel = 2, debug_id = 0)) { c =>
      def pushData(data1: Int, data2: Int): Unit = {
        c.io.push1.poke(true.B)
        c.io.wdata1.poke((new TestData).Lit(_.data -> data1.U))
        c.io.push2.poke(true.B)
        c.io.wdata2.poke((new TestData).Lit(_.data -> data2.U))
        debugSignals()
        c.clock.step(1)
        c.io.push1.poke(false.B)
        c.io.push2.poke(false.B)
      }

      def popData(expectData1: Int, expectData2: Int, expectValid1: Boolean, expectValid2: Boolean): Unit = {

        c.io.rdatas(0).expect((new TestData).Lit(_.data -> expectData1.U))
        c.io.rdatas(1).expect((new TestData).Lit(_.data -> expectData2.U))
        c.io.rvalids(0).expect(expectValid1.B)
        c.io.rvalids(1).expect(expectValid2.B)
        c.io.pop.poke(true.B)
        c.io.popN.poke(1.U)
        c.clock.step(1)
        c.io.pop.poke(false.B)
      }

      def debugSignals(): Unit = {
        println(s"empty: ${c.io.empty.peek().litValue}")
        println(s"full: ${c.io.full.peek().litValue}")
        println(s"rdatas: ${c.io.rdatas.map(_.peek().litValue).mkString(", ")}")
        println(s"rd0: ${c.io.rdatas(0).peek().litValue}")
        println(s"rvalids: ${c.io.rvalids.map(_.peek().litValue).mkString(", ")}")
      }

      c.io.clear.poke(true.B)
      c.clock.step(1)
      c.io.clear.poke(false.B)

      pushData(1, 2)
      pushData(3, 4)
      pushData(5, 6)

      popData(1, 2, true, true)
      popData(3, 4, true, true)
      popData(5, 6, true, true)


      pushData(7, 8)
      pushData(9, 10)


      popData(7, 8, true, true)
      popData(9, 10, true, true)

      c.io.clear.poke(true.B)
      c.clock.step(1)
      c.io.clear.poke(false.B)

      debugSignals()
    }
  }
}