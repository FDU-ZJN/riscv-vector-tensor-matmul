package Utils

import chisel3._
import chisel3.util.HasBlackBoxResource

class DpicStub extends BlackBox with HasBlackBoxResource {
  val io = IO(new Bundle{})
  addResource("/DpicStub.v")
}
