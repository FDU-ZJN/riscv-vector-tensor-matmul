# Report Assets Still Recommended

下面这些素材当前最值得补，补完后报告会完整很多：

1. `docs/wave_tensor_overview.png`
   - 内容：一次完整张量程序执行波形
   - 建议信号：
     - `clock`
     - `reset`
     - `pc`
     - `fetch queue valid/count`
     - `tensorEngine.io.cmd.valid/ready`
     - `tensorEngine.io.done`
     - `ebreak`

2. `docs/wave_tensor_mem.png`
   - 内容：张量访存和写回波形
   - 建议信号：
     - `tensorEngine.io.memReqValid`
     - `tensorEngine.io.memReqReady`
     - `tensorEngine.io.memReqWen`
     - `tensorEngine.io.memReqAddr[*]`
     - `tensorEngine.io.memRespValid[*]`
     - `dram.io.bank_valid[*]`

3. 如果课程要求“输入输出 log 截图”，建议再补两张终端截图：
   - `docs/tensor_sim_log.png`
   - `docs/rvv_sim_log.png`

4. 如果老师希望“RTL 实现图”更工程化，建议补一张自绘框图：
   - `docs/system_block_diagram.png`
   - 内容建议：Fetch / ID / EX / MEM / WB / TensorEngine / IROM / 8-bank DRAM

当前报告模板 `docs/report.tex` 已经能直接编写正文；没有这些图片时，会用占位框，不会卡住整体写作。
