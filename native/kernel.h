// The one numeric operation of the library: out[0..m) += scale * row[0..m), with Eigen's vector kernels.
#define EIGEN_MPL2_ONLY
#define EIGEN_NO_DEBUG
#include <Eigen/Core>
static inline void banana_axpy(float* out, const float* row, float scale, int m) {
  Eigen::Map<Eigen::VectorXf> sum(out, m);
  sum.noalias() += scale * Eigen::Map<const Eigen::VectorXf>(row, m);
}
