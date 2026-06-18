module IMACFpga (
  input  wire        clock,
  input  wire [31:0] a,
  input  wire [31:0] b,
  input  wire [31:0] c,
  output wire [31:0] p
);
  wire [31:0] mul_p;
  reg [31:0] c_s0;
  reg [31:0] add_s1;

  Imul imul_inst (
    .CLK (clock),
    .A   (a),
    .B   (b),
    .P   (mul_p)
  );

  always @(posedge clock) begin
    c_s0 <= c;
    add_s1 <= mul_p + c_s0;
  end

  assign p = add_s1;
endmodule
