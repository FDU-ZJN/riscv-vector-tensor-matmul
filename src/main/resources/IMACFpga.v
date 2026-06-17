module IMACFpga (
  input  wire        clock,
  input  wire [31:0] a,
  input  wire [31:0] b,
  input  wire [31:0] c,
  output wire [31:0] p
);
  reg [31:0] mul_s0;
  reg [31:0] add_s1;

  always @(posedge clock) begin
    mul_s0 <= a * b;
    add_s1 <= mul_s0 + c;
  end

  assign p = add_s1;
endmodule
